package cn.konghaomin.neorss.ui.articles

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cn.konghaomin.neorss.AppGraph
import cn.konghaomin.neorss.data.Counts
import cn.konghaomin.neorss.data.Entry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ArticlesUiState(
    val stream: String = "all",
    val queryInput: String = "",
    val appliedQuery: String = "",
    val semantic: Boolean = false,
    val entries: List<Entry> = emptyList(),
    val hasMore: Boolean = false,
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val refreshing: Boolean = false,
    val error: String? = null,
    val counts: Counts = Counts(),
    val semanticModel: String? = null,
)

class ArticlesViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = AppGraph.repo

    private val _state = MutableStateFlow(ArticlesUiState())
    val state: StateFlow<ArticlesUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repo.entryUpdates.collect { updated -> applyEntryUpdate(updated) }
        }
        refresh()
    }

    private fun applyEntryUpdate(updated: Entry) {
        _state.update { st ->
            if (st.entries.none { it.id == updated.id }) return@update st
            st.copy(entries = st.entries.map { if (it.id == updated.id) updated else it })
        }
    }

    fun setStream(stream: String) {
        if (_state.value.stream == stream) return
        _state.update { it.copy(stream = stream) }
        refresh()
    }

    fun onQueryInputChange(text: String) {
        _state.update { it.copy(queryInput = text) }
    }

    fun submitSearch() {
        _state.update { it.copy(appliedQuery = it.queryInput.trim(), semanticModel = null) }
        refresh()
    }

    fun setSemantic(enabled: Boolean) {
        if (_state.value.semantic == enabled) return
        _state.update { it.copy(semantic = enabled) }
        if (_state.value.appliedQuery.isNotBlank()) refresh()
    }

    fun clearSearch() {
        _state.update { it.copy(queryInput = "", appliedQuery = "", semanticModel = null) }
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(refreshing = true, error = null) }
            loadCounts()
            loadFirstPage()
            _state.update { it.copy(refreshing = false) }
        }
    }

    fun refreshCounts() {
        viewModelScope.launch { loadCounts() }
    }

    private suspend fun loadCounts() {
        runCatching { repo.counts() }.onSuccess { counts ->
            _state.update { it.copy(counts = counts) }
        }
    }

    private suspend fun loadFirstPage() {
        val snapshot = _state.value
        _state.update { it.copy(loading = true, error = null) }
        try {
            if (snapshot.semantic && snapshot.appliedQuery.isNotBlank()) {
                val result = repo.semanticSearch(snapshot.appliedQuery)
                _state.update {
                    it.copy(
                        entries = result.entries,
                        hasMore = false,
                        loading = false,
                        semanticModel = result.model,
                    )
                }
            } else {
                val page = repo.entries(
                    stream = snapshot.stream,
                    query = snapshot.appliedQuery,
                    limit = PAGE_SIZE,
                    offset = 0,
                )
                _state.update {
                    it.copy(
                        entries = page.entries,
                        hasMore = page.hasMore,
                        loading = false,
                        semanticModel = null,
                    )
                }
            }
        } catch (e: Exception) {
            _state.update { it.copy(loading = false, error = e.message ?: "加载失败") }
        }
    }

    fun loadMore() {
        val snapshot = _state.value
        if (snapshot.loading || snapshot.loadingMore || snapshot.refreshing) return
        if (!snapshot.hasMore || snapshot.semantic) return
        viewModelScope.launch {
            _state.update { it.copy(loadingMore = true) }
            try {
                val page = repo.entries(
                    stream = snapshot.stream,
                    query = snapshot.appliedQuery,
                    limit = PAGE_SIZE,
                    offset = snapshot.entries.size,
                )
                _state.update {
                    it.copy(
                        entries = it.entries + page.entries,
                        hasMore = page.hasMore,
                        loadingMore = false,
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(loadingMore = false, error = e.message ?: "加载更多失败") }
            }
        }
    }

    fun toggleRead(entry: Entry) {
        viewModelScope.launch {
            try {
                repo.patchEntry(entry.id, isRead = !entry.isRead)
                loadCounts()
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message ?: "操作失败") }
            }
        }
    }

    fun toggleStar(entry: Entry) {
        viewModelScope.launch {
            try {
                repo.patchEntry(entry.id, isStarred = !entry.isStarred)
                loadCounts()
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message ?: "操作失败") }
            }
        }
    }

    fun markAllRead() {
        val stream = _state.value.stream
        viewModelScope.launch {
            try {
                repo.markAllRead(stream)
                refresh()
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message ?: "操作失败") }
            }
        }
    }

    companion object {
        const val PAGE_SIZE = 50
    }
}
