package cn.konghaomin.neorss.ui.feeds

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cn.konghaomin.neorss.data.Feed
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.allowHardware

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FeedsTab(
    vm: FeedsViewModel,
    onOpenFeed: (Feed) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showAddDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.message) {
        val message = state.message
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            vm.clearMessage()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("订阅", fontWeight = FontWeight.Bold) },
            actions = {
                IconButton(onClick = { vm.refreshAllFeeds() }, modifier = Modifier.testTag("feeds_refresh_all")) {
                    if (state.refreshing) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = "刷新全部")
                    }
                }
            },
        )

        Box(modifier = Modifier.weight(1f)) {
            val error = state.error
            when {
                state.loading && state.rows.isEmpty() -> LoadingIndicator(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .testTag("feeds_loading"),
                )

                error != null && state.rows.isEmpty() -> Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .padding(horizontal = 24.dp)
                            .testTag("feeds_error"),
                    )
                    TextButton(onClick = { vm.refresh() }, modifier = Modifier.testTag("feeds_retry")) { Text("重试") }
                }

                state.rows.isEmpty() -> Text(
                    text = "还没有订阅源，点击右上角添加",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .testTag("feeds_empty"),
                )

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    items(
                        items = state.rows,
                        key = { row ->
                            when (row) {
                                is FeedRow.FolderHeader -> "folder_${row.folder.id}"
                                is FeedRow.FeedItem -> "feed_${row.feed.id}"
                            }
                        },
                    ) { row ->
                        when (row) {
                            is FeedRow.FolderHeader -> FolderRow(row, onToggle = { vm.toggleFolder(row.folder.id) })
                            is FeedRow.FeedItem -> FeedRowItem(
                                feed = row.feed,
                                depth = row.depth,
                                onClick = { onOpenFeed(row.feed) },
                                onRefresh = { vm.refreshFeed(row.feed) },
                                onMarkRead = { vm.markFeedRead(row.feed) },
                                onDelete = { vm.deleteFeed(row.feed) },
                            )
                        }
                    }
                }
            }
            FloatingActionButton(
                onClick = { showAddDialog = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp)
                    .testTag("feeds_add"),
            ) {
                Icon(Icons.Default.Add, contentDescription = "添加订阅")
            }
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }

    if (showAddDialog) {
        AddFeedDialog(
            adding = state.adding,
            error = state.addError,
            onDismiss = {
                vm.clearAddError()
                showAddDialog = false
            },
            onConfirm = { url, folder ->
                vm.addFeed(url, folder) { showAddDialog = false }
            },
        )
    }
}

@Composable
private fun FolderRow(row: FeedRow.FolderHeader, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(start = (12 + row.depth * 16).dp, end = 16.dp, top = 12.dp, bottom = 8.dp)
            .testTag("folder_${row.folder.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (row.expanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = row.folder.name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (row.folder.unread > 0) {
            UnreadBadge(row.folder.unread)
        }
    }
}

@Composable
private fun FeedRowItem(
    feed: Feed,
    depth: Int,
    onClick: () -> Unit,
    onRefresh: () -> Unit,
    onMarkRead: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = (12 + depth * 16).dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
            .testTag("feed_${feed.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FeedIcon(feed)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = feed.title.ifBlank { feed.url },
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!feed.lastError.isNullOrBlank()) {
                Text(
                    text = "同步异常：${feed.lastError}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (feed.unread > 0) {
            Spacer(Modifier.width(8.dp))
            UnreadBadge(feed.unread)
        }
        Box {
            IconButton(onClick = { menuOpen = true }, modifier = Modifier.testTag("feed_menu_${feed.id}")) {
                Icon(Icons.Default.MoreVert, contentDescription = "更多操作")
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("刷新") },
                    onClick = {
                        menuOpen = false
                        onRefresh()
                    },
                )
                DropdownMenuItem(
                    text = { Text("全部标为已读") },
                    onClick = {
                        menuOpen = false
                        onMarkRead()
                    },
                )
                DropdownMenuItem(
                    text = { Text("取消订阅") },
                    onClick = {
                        menuOpen = false
                        onDelete()
                    },
                )
            }
        }
    }
}

@Composable
private fun FeedIcon(feed: Feed) {
    val fallback = feed.title.trim().take(1).ifBlank { "?" }
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.size(32.dp),
    ) {
        if (!feed.iconUrl.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current)
                    .data(feed.iconUrl)
                    .allowHardware(false)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape),
            )
        } else {
            Box(contentAlignment = Alignment.Center) {
                Text(text = fallback, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun UnreadBadge(count: Long) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Text(
            text = if (count > 999) "999+" else count.toString(),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun AddFeedDialog(
    adding: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    var url by remember { mutableStateOf("") }
    var folder by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { if (!adding) onDismiss() },
        title = { Text("添加订阅") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("RSS 地址或 RSSHub 路由") },
                    placeholder = { Text("https://example.com/feed.xml 或 rsshub://...") },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_feed_url"),
                )
                OutlinedTextField(
                    value = folder,
                    onValueChange = { folder = it },
                    label = { Text("目录（可选）") },
                    placeholder = { Text("如：技术/前端") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_feed_folder"),
                )
                if (error != null) {
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.testTag("add_feed_error"),
                    )
                }
                if (adding) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("正在抓取订阅源…", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(url, folder) },
                enabled = !adding,
                modifier = Modifier.testTag("add_feed_confirm"),
            ) { Text("添加") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !adding) { Text("取消") }
        },
    )
}
