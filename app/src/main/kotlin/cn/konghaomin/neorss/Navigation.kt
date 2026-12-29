package cn.konghaomin.neorss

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
import cn.konghaomin.neorss.ui.AppViewModel
import cn.konghaomin.neorss.ui.SessionState
import cn.konghaomin.neorss.ui.home.HomeScreen
import cn.konghaomin.neorss.ui.login.LoginScreen
import cn.konghaomin.neorss.ui.reader.ReaderScreen
import cn.konghaomin.neorss.ui.theme.NeoRssTheme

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
            when (val current = session) {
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
