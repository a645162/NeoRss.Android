package cn.konghaomin.rss

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import cn.konghaomin.rss.ui.AppViewModel
import cn.konghaomin.rss.ui.SessionState
import cn.konghaomin.rss.ui.home.HomeScreen
import cn.konghaomin.rss.ui.login.LoginScreen
import cn.konghaomin.rss.ui.reader.ReaderScreen
import cn.konghaomin.rss.ui.theme.NeoRssTheme

@Composable
fun AppRoot() {
    val appVm: AppViewModel = viewModel()
    val session by appVm.session.collectAsStateWithLifecycle()
    val themeMode by appVm.themeMode.collectAsStateWithLifecycle()
    val darkTheme = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }

    NeoRssTheme(darkTheme = darkTheme) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            AnimatedContent(
                targetState = session,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    (
                        fadeIn(tween(360, delayMillis = 60)) +
                            slideInVertically(tween(440, easing = FastOutSlowInEasing)) { it / 24 } +
                            scaleIn(tween(440, easing = FastOutSlowInEasing), initialScale = 0.97f)
                        ) togetherWith fadeOut(tween(180))
                },
                label = "sessionSwitch",
            ) { current ->
                when (current) {
                    SessionState.Loading -> Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }

                    SessionState.LoggedOut -> LoginScreen(appVm = appVm)

                    is SessionState.LoggedIn -> HomeNavigation(appVm = appVm, darkTheme = darkTheme)
                }
            }
        }
    }
}

@Composable
private fun HomeNavigation(appVm: AppViewModel, darkTheme: Boolean) {
    val backStack = rememberNavBackStack(HomeRoute)
    val pendingEntry by AppGraph.openEntryId.collectAsStateWithLifecycle()
    LaunchedEffect(pendingEntry) {
        val entryId = pendingEntry
        if (entryId != null) {
            backStack.add(ReaderRoute(entryId))
            AppGraph.openEntryId.value = null
        }
    }

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        transitionSpec = {
            (
                slideInHorizontally(tween(400, easing = FastOutSlowInEasing)) { it / 4 } +
                    fadeIn(tween(300, delayMillis = 40))
                ) togetherWith (
                slideOutHorizontally(tween(320, easing = FastOutSlowInEasing)) { -it / 8 } +
                    fadeOut(tween(220))
                )
        },
        popTransitionSpec = {
            (
                slideInHorizontally(tween(380, easing = FastOutSlowInEasing)) { -it / 4 } +
                    fadeIn(tween(280))
                ) togetherWith (
                slideOutHorizontally(tween(320, easing = FastOutSlowInEasing)) { it / 5 } +
                    fadeOut(tween(220))
                )
        },
        entryProvider = entryProvider {
            entry<HomeRoute> {
                HomeScreen(
                    appVm = appVm,
                    onOpenEntry = { entry -> backStack.add(ReaderRoute(entry.id)) },
                )
            }
            entry<ReaderRoute> { key ->
                ReaderScreen(
                    entryId = key.entryId,
                    darkTheme = darkTheme,
                    onBack = { backStack.removeLastOrNull() },
                )
            }
        },
    )
}
