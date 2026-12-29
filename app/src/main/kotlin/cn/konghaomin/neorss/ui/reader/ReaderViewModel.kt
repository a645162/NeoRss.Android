package cn.konghaomin.neorss.ui.reader

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cn.konghaomin.neorss.AppGraph
import cn.konghaomin.neorss.data.Entry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReaderUiState(
    val loading: Boolean = true,
    val entry: Entry? = null,
    val error: String? = null,
    val analyzing: Boolean = false,
    val actionError: String? = null,
)

class ReaderViewModel(application: Application, private val entryId: Long) : AndroidViewModel(application) {
    private val repo = AppGraph.repo

    private val _state = MutableStateFlow(ReaderUiState())
    val state: StateFlow<ReaderUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            try {
                val entry = repo.entry(entryId)
                _state.update { it.copy(loading = false, entry = entry) }
                if (!entry.isRead) {
                    runCatching { repo.patchEntry(entryId, isRead = true) }.onSuccess { updated ->
                        _state.update { it.copy(entry = updated) }
                    }
                }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = e.message ?: "加载文章失败") }
            }
        }
    }

    fun toggleStar() {
        val entry = _state.value.entry ?: return
        viewModelScope.launch {
            try {
                val updated = repo.patchEntry(entry.id, isStarred = !entry.isStarred)
                _state.update { it.copy(entry = updated, actionError = null) }
            } catch (e: Exception) {
                _state.update { it.copy(actionError = e.message ?: "操作失败") }
            }
        }
    }

    fun toggleRead() {
        val entry = _state.value.entry ?: return
        viewModelScope.launch {
            try {
                val updated = repo.patchEntry(entry.id, isRead = !entry.isRead)
                _state.update { it.copy(entry = updated, actionError = null) }
            } catch (e: Exception) {
                _state.update { it.copy(actionError = e.message ?: "操作失败") }
            }
        }
    }

    fun analyze() {
        val entry = _state.value.entry ?: return
        if (_state.value.analyzing) return
        viewModelScope.launch {
            _state.update { it.copy(analyzing = true, actionError = null) }
            try {
                val updated = repo.analyzeEntry(entry.id)
                _state.update { it.copy(analyzing = false, entry = updated) }
            } catch (e: Exception) {
                _state.update { it.copy(analyzing = false, actionError = e.message ?: "AI 分析失败") }
            }
        }
    }

    fun clearActionError() {
        _state.update { it.copy(actionError = null) }
    }
}
