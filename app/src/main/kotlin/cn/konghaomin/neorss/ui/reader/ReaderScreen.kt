package cn.konghaomin.rss.ui.reader

import android.content.Intent
import android.net.Uri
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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cn.konghaomin.rss.data.Entry
import cn.konghaomin.rss.ui.anim.staggeredEnter
import cn.konghaomin.rss.ui.components.StarButton
import cn.konghaomin.rss.util.ContentBlock
import cn.konghaomin.rss.util.HtmlBlocks
import cn.konghaomin.rss.util.TimeFormat
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.allowHardware

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ReaderScreen(
    entryId: Long,
    darkTheme: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val application = LocalContext.current.applicationContext as android.app.Application
    val vm: ReaderViewModel = viewModel(
        key = "reader-$entryId",
        factory = viewModelFactory {
            initializer { ReaderViewModel(application, entryId) }
        },
    )
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var menuOpen by remember { mutableStateOf(false) }
    val entry = state.entry

    LaunchedEffect(state.actionError) {
        val message = state.actionError
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            vm.clearActionError()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .semantics { testTagsAsResourceId = true }
            .testTag("reader_screen"),
    ) {
        TopAppBar(
            title = {
                Text(
                    text = entry?.feedTitle.orEmpty().ifBlank { "阅读" },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("reader_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                }
            },
            actions = {
                if (entry != null) {
                    StarButton(
                        starred = entry.isStarred,
                        onClick = { vm.toggleStar() },
                        modifier = Modifier.testTag("reader_star"),
                    )
                    IconButton(
                        onClick = { vm.analyze() },
                        enabled = !state.analyzing,
                        modifier = Modifier.testTag("reader_analyze"),
                    ) {
                        AnimatedContent(
                            targetState = state.analyzing,
                            transitionSpec = {
                                (fadeIn(tween(180)) + scaleIn(tween(240, easing = FastOutSlowInEasing), initialScale = 0.6f)) togetherWith
                                    (fadeOut(tween(120)) + scaleOut(tween(160), targetScale = 0.6f))
                            },
                            label = "readerAnalyzeIcon",
                        ) { analyzing ->
                            if (analyzing) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Text("AI", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }, modifier = Modifier.testTag("reader_menu")) {
                            Icon(Icons.Default.MoreVert, contentDescription = "更多操作")
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("在浏览器打开") },
                                onClick = {
                                    menuOpen = false
                                    val url = entry.url
                                    if (!url.isNullOrBlank()) {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                        }
                                    }
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("分享") },
                                onClick = {
                                    menuOpen = false
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, entry.title)
                                        putExtra(Intent.EXTRA_TEXT, listOfNotNull(entry.title, entry.url).joinToString("\n"))
                                    }
                                    runCatching { context.startActivity(Intent.createChooser(share, "分享文章")) }
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(if (entry.isRead) "标为未读" else "标为已读") },
                                onClick = {
                                    menuOpen = false
                                    vm.toggleRead()
                                },
                            )
                        }
                    }
                }
            },
        )

        if (state.analyzing) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(2.dp))
        }

        Box(modifier = Modifier.weight(1f)) {
            val error = state.error
            when {
                state.loading && entry == null -> LoadingIndicator(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .testTag("reader_loading"),
                )

                error != null && entry == null -> Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .padding(horizontal = 24.dp)
                            .testTag("reader_error"),
                    )
                    TextButton(onClick = { vm.load() }, modifier = Modifier.testTag("reader_retry")) { Text("重试") }
                }

                entry != null -> ReaderContent(entry = entry)
            }
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Composable
private fun ReaderContent(entry: Entry) {
    val blocks = remember(entry.id, entry.contentHtml) {
        HtmlBlocks.parse(entry.contentHtml, entry.feedSiteUrl ?: entry.url)
    }
    val meta = listOfNotNull(
        entry.feedTitle.takeIf { it.isNotBlank() },
        entry.author?.takeIf { it.isNotBlank() },
        TimeFormat.absolute(entry.publishedAt).takeIf { it.isNotBlank() },
    ).joinToString(" · ")

    val listState = rememberLazyListState()
    val hasAi = !entry.aiSummary.isNullOrBlank() || entry.aiTags.isNotEmpty()
    var showAi by remember(entry.id) { mutableStateOf(false) }
    LaunchedEffect(hasAi) {
        if (hasAi) showAi = true
    }

    val rawProgress by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val total = info.totalItemsCount
            val first = info.visibleItemsInfo.firstOrNull()
            val last = info.visibleItemsInfo.lastOrNull()
            when {
                total <= 1 || first == null || last == null -> 0f
                last.index >= total - 1 && last.offset + last.size <= info.viewportEndOffset + 4 -> 1f
                else -> {
                    val fraction = if (first.size > 0) (-first.offset).toFloat() / first.size.toFloat() else 0f
                    ((first.index + fraction) / (total - 1)).coerceIn(0f, 1f)
                }
            }
        }
    }
    val progress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessLow),
        label = "readingProgress",
    )

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("reader_content"),
        ) {
            item(key = "header") {
                SelectionContainer {
                    Column(
                        modifier = Modifier
                            .padding(horizontal = 18.dp, vertical = 12.dp)
                            .staggeredEnter("reader-header-${entry.id}"),
                    ) {
                        Text(
                            text = entry.title.ifBlank { "(无标题)" },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("reader_title"),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (hasAi) {
                item(key = "ai") {
                    AnimatedVisibility(
                        visible = showAi,
                        enter = expandVertically(tween(380, easing = FastOutSlowInEasing)) +
                            fadeIn(tween(300)) +
                            scaleIn(tween(340, easing = FastOutSlowInEasing), initialScale = 0.96f),
                        exit = shrinkVertically(tween(220, easing = FastOutSlowInEasing)) + fadeOut(tween(160)),
                    ) {
                        AiCard(entry = entry)
                    }
                }
            }
            itemsIndexed(
                items = blocks,
                key = { _, block ->
                    when (block) {
                        is ContentBlock.Text -> "text_${block.content.text.hashCode()}"
                        is ContentBlock.Image -> "img_${block.url.hashCode()}"
                    }
                },
            ) { index, block ->
                val enterKey = "block-${entry.id}-$index"
                when (block) {
                    is ContentBlock.Text -> SelectionContainer {
                        Text(
                            text = block.content,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 6.dp)
                                .staggeredEnter(enterKey, index = index + 1, stepMillis = 24, maxStaggerSteps = 6),
                        )
                    }

                    is ContentBlock.Image -> AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(block.url)
                            .allowHardware(false)
                            .build(),
                        contentDescription = null,
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 160.dp)
                            .padding(horizontal = 18.dp, vertical = 6.dp)
                            .staggeredEnter(enterKey, index = index + 1, stepMillis = 24, maxStaggerSteps = 6),
                    )
                }
            }
            item(key = "footer") {
                Spacer(Modifier.height(32.dp))
            }
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(2.dp)
                .graphicsLayer { alpha = if (progress > 0.002f) 1f else 0f },
            color = MaterialTheme.colorScheme.primary,
            trackColor = Color.Transparent,
        )
    }
}

@Composable
private fun AiCard(entry: Entry) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 6.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "AI 摘要",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                entry.aiScore?.let { score ->
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "相关度 ${score.toInt()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("reader_ai_score"),
                    )
                }
            }
            if (!entry.aiSummary.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = entry.aiSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.testTag("reader_ai_summary"),
                )
            }
            if (entry.aiTags.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    entry.aiTags.forEach { tag ->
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
    }
}
