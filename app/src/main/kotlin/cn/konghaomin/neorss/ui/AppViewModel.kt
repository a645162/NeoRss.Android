package cn.konghaomin.neorss.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cn.konghaomin.neorss.AppGraph
import cn.konghaomin.neorss.data.ApiException
import cn.konghaomin.neorss.data.SessionStore
import cn.konghaomin.neorss.data.User
import cn.konghaomin.neorss.push.PushManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface SessionState {
    data object Loading : SessionState
    data object LoggedOut : SessionState
    data class LoggedIn(val user: User) : SessionState
}

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = AppGraph.repo

    private val _session = MutableStateFlow<SessionState>(SessionState.Loading)
    val session: StateFlow<SessionState> = _session.asStateFlow()

    private val _themeMode = MutableStateFlow(AppGraph.session.themeMode.ifEmpty { "system" })
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    init {
        viewModelScope.launch { bootstrap() }
    }

    private suspend fun bootstrap() {
        if (AppGraph.session.token.isNullOrEmpty()) {
            _session.value = SessionState.LoggedOut
            return
        }
        try {
            val user = repo.me()
            AppGraph.session.cachedUser = user
            _session.value = SessionState.LoggedIn(user)
            launchPushSync()
        } catch (e: ApiException) {
            if (e.code == 401) {
                AppGraph.session.clear()
                _session.value = SessionState.LoggedOut
            } else {
                val cached = AppGraph.session.cachedUser
                _session.value = if (cached != null) SessionState.LoggedIn(cached) else SessionState.LoggedOut
            }
        } catch (e: Exception) {
            val cached = AppGraph.session.cachedUser
            _session.value = if (cached != null) SessionState.LoggedIn(cached) else SessionState.LoggedOut
        }
    }

    suspend fun login(baseUrl: String, email: String, password: String): String? {
        return try {
            val result = repo.login(baseUrl, email, password)
            AppGraph.session.cachedUser = result.user
            _session.value = SessionState.LoggedIn(result.user)
            launchPushSync()
            null
        } catch (e: ApiException) {
            e.message ?: "登录失败"
        } catch (e: Exception) {
            e.message ?: "登录失败"
        }
    }

    private fun launchPushSync() {
        viewModelScope.launch {
            runCatching { PushManager.sync(getApplication()) }
        }
    }

    fun logout() {
        viewModelScope.launch {
            runCatching { PushManager.unregisterAll(getApplication()) }
            runCatching { repo.logout() }
            AppGraph.session.clear()
            _session.value = SessionState.LoggedOut
        }
    }

    fun setThemeMode(mode: String) {
        _themeMode.value = mode
        AppGraph.session.themeMode = mode
        viewModelScope.launch {
            runCatching { repo.updateTheme(mode) }
        }
    }

    fun serverUrl(): String = AppGraph.session.baseUrl

    companion object {
        const val DEFAULT_SERVER = SessionStore.DEFAULT_BASE_URL
    }
}
