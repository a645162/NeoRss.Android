package cn.konghaomin.neorss.ui.feeds

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cn.konghaomin.neorss.AppGraph
import cn.konghaomin.neorss.data.Feed
import cn.konghaomin.neorss.data.Folder
import cn.konghaomin.neorss.push.LiveUpdates
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface FeedRow {
    data class FolderHeader(
        val folder: Folder,
        val depth: Int,
        val expanded: Boolean,
        val feedCount: Int,
    ) : FeedRow

    data class FeedItem(val feed: Feed, val depth: Int) : FeedRow
}

data class FeedsUiState(
    val loading: Boolean = false,
    val refreshing: Boolean = false,
    val error: String? = null,
    val message: String? = null,
    val rows: List<FeedRow> = emptyList(),
    val collapsed: Set<String> = emptySet(),
    val adding: Boolean = false,
    val addError: String? = null,
    val busyFeedId: Long? = null,
)

class FeedsViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = AppGraph.repo

    private var folders: List<Folder> = emptyList()
    private var feeds: List<Feed> = emptyList()

    private val _state = MutableStateFlow(FeedsUiState())
    val state: StateFlow<FeedsUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            try {
                val foldersDeferred = async { repo.folders() }
                val feedsDeferred = async { repo.feeds() }
                val foldersResponse = foldersDeferred.await()
                folders = foldersResponse.folders
                feeds = feedsDeferred.await()
                rebuildRows()
                _state.update { it.copy(loading = false) }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = e.message ?: "加载订阅失败") }
            }
        }
    }

    fun toggleFolder(id: String) {
        val current = _state.value.collapsed
        _state.update {
            it.copy(collapsed = if (current.contains(id)) current - id else current + id)
        }
        rebuildRows()
    }

    private fun rebuildRows() {
        val collapsed = _state.value.collapsed
        val feedByFolder = feeds.groupBy { feed ->
            feed.folderId ?: folders.firstOrNull { it.path == feed.folder }?.id
        }
        val childFolders = folders.groupBy { it.parentId }.mapValues { (_, list) ->
            list.sortedWith(compareBy<Folder> { it.position }.thenBy { it.name })
        }
        val rows = mutableListOf<FeedRow>()

        fun addFolder(folder: Folder, depth: Int) {
            val children = childFolders[folder.id].orEmpty()
            val directFeeds = feedByFolder[folder.id].orEmpty()
            val expanded = !collapsed.contains(folder.id)
            val totalInSubtree = countSubtreeFolders(folder.id, childFolders)
            val feedCount = directFeeds.size + totalInSubtree
            rows += FeedRow.FolderHeader(folder, depth, expanded, feedCount)
            if (expanded) {
                children.forEach { addFolder(it, depth + 1) }
                directFeeds.sortedBy { it.position }.forEach { rows += FeedRow.FeedItem(it, depth + 1) }
            }
        }

        childFolders[null].orEmpty().forEach { addFolder(it, 0) }
        feedByFolder[null].orEmpty().sortedBy { it.position }.forEach { rows += FeedRow.FeedItem(it, 0) }
        _state.update { it.copy(rows = rows) }
    }

    private fun countSubtreeFolders(folderId: String, childFolders: Map<String?, List<Folder>>): Int {
        val children = childFolders[folderId].orEmpty()
        return children.size + children.sumOf { countSubtreeFolders(it.id, childFolders) }
    }

    fun addFeed(url: String, folder: String, onDone: () -> Unit) {
        if (url.isBlank()) {
            _state.update { it.copy(addError = "请输入订阅地址") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(adding = true, addError = null) }
            try {
                repo.addFeed(url, folder.ifBlank { null })
                _state.update { it.copy(adding = false) }
                onDone()
                refresh()
            } catch (e: Exception) {
                _state.update { it.copy(adding = false, addError = e.message ?: "添加订阅失败") }
            }
        }
    }

    fun clearAddError() {
        _state.update { it.copy(addError = null) }
    }

    fun refreshFeed(feed: Feed) {
        viewModelScope.launch {
            _state.update { it.copy(busyFeedId = feed.id, message = "正在刷新：${feed.title}") }
            try {
                val report = repo.refreshFeed(feed.id)
                val suffix = if (report.notModified) "无更新" else "新增 ${report.newEntries} 篇"
                _state.update { it.copy(message = "${feed.title}：$suffix") }
            } catch (e: Exception) {
                _state.update { it.copy(message = e.message ?: "刷新失败") }
            } finally {
                _state.update { it.copy(busyFeedId = null) }
                refresh()
            }
        }
    }

    fun refreshAllFeeds() {
        val app = getApplication<Application>()
        viewModelScope.launch {
            _state.update { it.copy(refreshing = true) }
            LiveUpdates.startSync(app)
            try {
                val list = runCatching { repo.feeds() }.getOrDefault(emptyList())
                val total = list.size
                var done = 0
                var added = 0L
                for (feed in list) {
                    LiveUpdates.startSync(app, done, total)
                    runCatching { repo.refreshFeed(feed.id) }.onSuccess { added += it.newEntries }
                    done += 1
                    LiveUpdates.startSync(app, done, total)
                }
                _state.update { it.copy(message = "已刷新 $done 个订阅源，新增 $added 篇文章") }
            } catch (e: Exception) {
                _state.update { it.copy(message = e.message ?: "刷新失败") }
            } finally {
                LiveUpdates.stopSync(app)
                _state.update { it.copy(refreshing = false) }
            }
            refresh()
        }
    }

    fun markFeedRead(feed: Feed) {
        viewModelScope.launch {
            try {
                repo.markFeedRead(feed.id)
                _state.update { it.copy(message = "已将「${feed.title}」全部标为已读") }
                refresh()
            } catch (e: Exception) {
                _state.update { it.copy(message = e.message ?: "操作失败") }
            }
        }
    }

    fun deleteFeed(feed: Feed) {
        viewModelScope.launch {
            try {
                repo.deleteFeed(feed.id)
                _state.update { it.copy(message = "已取消订阅「${feed.title}」") }
                refresh()
            } catch (e: Exception) {
                _state.update { it.copy(message = e.message ?: "删除失败") }
            }
        }
    }

    fun clearMessage() {
        _state.update { it.copy(message = null) }
    }
}
