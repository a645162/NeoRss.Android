package cn.konghaomin.rss.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.navigationsuite.ExperimentalMaterial3AdaptiveNavigationSuiteApi
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.lifecycle.viewmodel.compose.viewModel
import cn.konghaomin.rss.data.Entry
import cn.konghaomin.rss.ui.AppViewModel
import cn.konghaomin.rss.ui.articles.ArticlesTab
import cn.konghaomin.rss.ui.articles.ArticlesViewModel
import cn.konghaomin.rss.ui.feeds.FeedsTab
import cn.konghaomin.rss.ui.feeds.FeedsViewModel
import cn.konghaomin.rss.ui.settings.SettingsTab
import cn.konghaomin.rss.ui.settings.SettingsViewModel

@OptIn(
    ExperimentalComposeUiApi::class,
    ExperimentalMaterial3AdaptiveApi::class,
    ExperimentalMaterial3AdaptiveNavigationSuiteApi::class,
)
@Composable
fun HomeScreen(
    appVm: AppViewModel,
    onOpenEntry: (Entry) -> Unit,
    modifier: Modifier = Modifier,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val articlesVm: ArticlesViewModel = viewModel()
    val feedsVm: FeedsViewModel = viewModel()
    val settingsVm: SettingsViewModel = viewModel()

    LaunchedEffect(tab) {
        if (tab == 0) {
            articlesVm.refreshCounts()
        } else if (tab == 1) {
            feedsVm.refresh()
        }
    }

    // Adaptive navigation per Material 3 guidelines: bottom bar on phones,
    // navigation rail on tablets/foldables with wide windows.
    val adaptiveInfo = currentWindowAdaptiveInfo()
    val navigationSuiteType = NavigationSuiteScaffoldDefaults.navigationSuiteType(adaptiveInfo)

    NavigationSuiteScaffold(
        navigationSuiteType = navigationSuiteType,
        modifier = modifier.semantics { testTagsAsResourceId = true },
        navigationItems = {
            NavigationSuiteItem(
                selected = tab == 0,
                onClick = { tab = 0 },
                icon = { Icon(Icons.Default.List, contentDescription = null) },
                label = { Text("文章") },
                modifier = Modifier.testTag("tab_articles"),
            )
            NavigationSuiteItem(
                selected = tab == 1,
                onClick = { tab = 1 },
                icon = { Icon(Icons.Default.Menu, contentDescription = null) },
                label = { Text("订阅") },
                modifier = Modifier.testTag("tab_feeds"),
            )
            NavigationSuiteItem(
                selected = tab == 2,
                onClick = { tab = 2 },
                icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                label = { Text("设置") },
                modifier = Modifier.testTag("tab_settings"),
            )
        },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = tab,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    val forward = targetState > initialState
                    (
                        fadeIn(tween(280, delayMillis = 30)) +
                            slideInHorizontally(tween(360, easing = FastOutSlowInEasing)) { width ->
                                if (forward) width / 12 else -width / 12
                            } +
                            scaleIn(tween(360, easing = FastOutSlowInEasing), initialScale = 0.985f)
                        ) togetherWith (
                        fadeOut(tween(170)) +
                            slideOutHorizontally(tween(260, easing = FastOutSlowInEasing)) { width ->
                                if (forward) -width / 16 else width / 16
                            } +
                            scaleOut(tween(260, easing = FastOutSlowInEasing), targetScale = 0.99f)
                        )
                },
                label = "tabContent",
            ) { current ->
                when (current) {
                    0 -> ArticlesTab(vm = articlesVm, onOpenEntry = onOpenEntry)
                    1 -> FeedsTab(
                        vm = feedsVm,
                        onOpenFeed = { feed ->
                            articlesVm.setStream("feed:${feed.id}")
                            tab = 0
                        },
                    )
                    else -> SettingsTab(vm = settingsVm, appVm = appVm)
                }
            }
        }
    }
}
