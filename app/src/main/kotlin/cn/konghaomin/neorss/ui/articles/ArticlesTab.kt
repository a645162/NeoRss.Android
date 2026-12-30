package cn.konghaomin.rss.ui.articles

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cn.konghaomin.rss.data.Entry
import cn.konghaomin.rss.ui.anim.staggeredEnter
import cn.konghaomin.rss.ui.components.StarButton
import cn.konghaomin.rss.util.TimeFormat
import kotlinx.coroutines.flow.distinctUntilChanged

private val STREAMS = listOf(
    "all" to "全部",
    "unread" to "未读",
    "starred" to "星标",
    "ai" to "AI",
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ArticlesTab(vm: ArticlesViewModel, onOpenEntry: (Entry) -> Unit, modifier: Modifier = Modifier) {
    val state by vm.state.collectAsStateWithLifecycle()

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("NeoRss", fontWeight = FontWeight.Bold)
                    AnimatedVisibility(
                        visible = state.counts.unread > 0,
                        enter = fadeIn(tween(200)) + scaleIn(tween(280, easing = FastOutSlowInEasing), initialScale = 0.7f),
                        exit = fadeOut(tween(140)) + scaleOut(tween(200), targetScale = 0.7f),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Spacer(Modifier.width(10.dp))
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ) {
                                AnimatedContent(
                                    targetState = state.counts.unread,
                                    transitionSpec = {
                                        (fadeIn(tween(180)) + slideInVertically(tween(220, easing = FastOutSlowInEasing)) { it }) togetherWith
                                            (fadeOut(tween(140)) + slideOutVertically(tween(180, easing = FastOutSlowInEasing)) { -it })
                                    },
                                    label = "unreadCount",
                                ) { unread ->
                                    Text(
                                        text = "$unread 未读",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                            .testTag("articles_unread"),
                                    )
                                }
                            }
                        }
                    }
                }
            },
            actions = {
                IconButton(onClick = { vm.markAllRead() }, modifier = Modifier.testTag("articles_mark_all")) {
                    Icon(Icons.Default.Done, contentDescription = "全部已读")
                }
                IconButton(onClick = { vm.refresh() }, modifier = Modifier.testTag("articles_refresh")) {
                    Icon(Icons.Default.Refresh, contentDescription = "刷新")
                }
            },
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            STREAMS.forEach { (key, label) ->
                ToggleButton(
                    checked = state.stream == key,
                    onCheckedChange = { if (it) vm.setStream(key) },
                    modifier = Modifier.testTag("stream_$key"),
                ) {
                    Text(label)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = state.queryInput,
                onValueChange = vm::onQueryInputChange,
                placeholder = { Text("搜索标题 / 摘要") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    AnimatedVisibility(
                        visible = state.queryInput.isNotEmpty(),
                        enter = fadeIn(tween(160)) + scaleIn(tween(220, easing = FastOutSlowInEasing), initialScale = 0.6f),
                        exit = fadeOut(tween(120)) + scaleOut(tween(160), targetScale = 0.6f),
                    ) {
                        IconButton(onClick = { vm.clearSearch() }) {
                            Icon(Icons.Default.Clear, contentDescription = "清除")
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { vm.submitSearch() }),
                modifier = Modifier
                    .weight(1f)
                    .testTag("articles_search"),
            )
            Spacer(Modifier.width(8.dp))
            ToggleButton(
                checked = state.semantic,
                onCheckedChange = { vm.setSemantic(it) },
                modifier = Modifier.testTag("semantic_toggle"),
            ) {
                Text("语义")
            }
        }

        AnimatedVisibility(
            visible = state.semantic && state.appliedQuery.isNotBlank() && state.semanticModel != null,
            enter = expandVertically(tween(280, easing = FastOutSlowInEasing)) + fadeIn(tween(220)),
            exit = shrinkVertically(tween(220, easing = FastOutSlowInEasing)) + fadeOut(tween(140)),
        ) {
            Text(
                text = "语义检索 · ${state.semanticModel.orEmpty()}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
            )
        }

        Box(modifier = Modifier.weight(1f)) {
            val error = state.error
            when {
                state.loading && state.entries.isEmpty() -> LoadingIndicator(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .testTag("articles_loading"),
                )

                error != null && state.entries.isEmpty() -> Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier
                            .padding(horizontal = 24.dp)
                            .testTag("articles_error"),
                    )
                    TextButton(onClick = { vm.refresh() }, modifier = Modifier.testTag("articles_retry")) {
                        Text("重试")
                    }
                }

                state.entries.isEmpty() -> Text(
                    text = "暂无文章",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .testTag("articles_empty"),
                )

                else -> {
                    val listState = rememberLazyListState()
                    LaunchedEffect(listState, state.entries.size, state.hasMore) {
                        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
                            .distinctUntilChanged()
                            .collect { lastVisible ->
                                if (lastVisible >= state.entries.size - 3) vm.loadMore()
                            }
                    }
                    PullToRefreshBox(
                        isRefreshing = state.refreshing,
                        onRefresh = { vm.refresh() },
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                            itemsIndexed(state.entries, key = { _, entry -> entry.id }) { index, entry ->
                                EntryRow(
                                    entry = entry,
                                    onClick = { onOpenEntry(entry) },
                                    onToggleRead = { vm.toggleRead(entry) },
                                    onToggleStar = { vm.toggleStar(entry) },
                                    modifier = Modifier
                                        .animateItem()
                                        .staggeredEnter(entry.id, index),
                                )
                            }
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    AnimatedContent(
                                        targetState = when {
                                            state.loadingMore -> 0
                                            state.hasMore -> 1
                                            else -> 2
                                        },
                                        transitionSpec = {
                                            fadeIn(tween(200)) togetherWith fadeOut(tween(150))
                                        },
                                        label = "listFooter",
                                    ) { footerState ->
                                        when (footerState) {
                                            0 -> CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                            1 -> TextButton(onClick = { vm.loadMore() }) { Text("加载更多") }
                                            else -> Text(
                                                text = "没有更多了",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EntryRow(
    entry: Entry,
    onClick: () -> Unit,
    onToggleRead: () -> Unit,
    onToggleStar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dotProgress by animateFloatAsState(
        targetValue = if (entry.isRead) 0f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "unreadDot",
    )
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 7.dp)
                    .size(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = dotProgress
                            scaleY = dotProgress
                            alpha = dotProgress
                        }
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title.ifBlank { "(无标题)" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (entry.isRead) FontWeight.Normal else FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val snippet = if (!entry.aiSummary.isNullOrBlank()) entry.aiSummary else entry.summary
                if (!snippet.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = snippet,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = entry.feedTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (entry.folder.isNotBlank()) {
                        Text(
                            text = " · ${entry.folder}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = " · ${TimeFormat.relative(entry.publishedAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                if (entry.aiTags.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        entry.aiTags.take(3).forEach { tag ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ) {
                                Text(
                                    text = tag,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
            }
            StarButton(
                starred = entry.isStarred,
                onClick = onToggleStar,
                modifier = Modifier.testTag("entry_star_${entry.id}"),
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    }
}
