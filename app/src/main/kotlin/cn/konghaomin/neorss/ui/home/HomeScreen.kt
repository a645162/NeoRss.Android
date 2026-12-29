package cn.konghaomin.neorss.ui.home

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
import cn.konghaomin.neorss.data.Entry
import cn.konghaomin.neorss.ui.AppViewModel
import cn.konghaomin.neorss.ui.articles.ArticlesTab
import cn.konghaomin.neorss.ui.articles.ArticlesViewModel
import cn.konghaomin.neorss.ui.feeds.FeedsTab
import cn.konghaomin.neorss.ui.feeds.FeedsViewModel
import cn.konghaomin.neorss.ui.settings.SettingsTab
import cn.konghaomin.neorss.ui.settings.SettingsViewModel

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
            when (tab) {
                0 -> ArticlesTab(vm = articlesVm, onOpenEntry = onOpenEntry)
                1 -> FeedsTab(
                    vm = feedsVm,
                    onOpenFeed = { feed ->
                        articlesVm.setStream("feed:${feed.id}")
                        tab = 0
                    },
                )
                2 -> SettingsTab(vm = settingsVm, appVm = appVm)
            }
        }
    }
}
