package cn.konghaomin.neorss.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cn.konghaomin.neorss.AppGraph
import cn.konghaomin.neorss.data.AiSettings
import cn.konghaomin.neorss.data.AiSettingsUpdate
import cn.konghaomin.neorss.push.PushManager
import cn.konghaomin.neorss.push.PushProviderStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val ai: AiSettings = AiSettings(),
    val savingAi: Boolean = false,
    val testingAi: Boolean = false,
    val aiMessage: String? = null,
    val aiMessageIsError: Boolean = false,
    val pushEnabled: Boolean = true,
    val pushStatuses: List<PushProviderStatus> = emptyList(),
    val pushBusy: Boolean = false,
    val pushMessage: String? = null,
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = AppGraph.repo

    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            try {
                val ai = repo.aiSettings()
                val settings = runCatching { repo.settings() }.getOrNull()
                val app = getApplication<Application>()
                if (settings != null) {
                    PushManager.setEnabled(app, settings.pushEnabled)
                }
                val pushEnabled = settings?.pushEnabled ?: PushManager.isEnabled(app)
                _state.update {
                    it.copy(
                        loading = false,
                        ai = ai,
                        pushEnabled = pushEnabled,
                        pushStatuses = PushManager.statuses(app),
                    )
                }
                if (pushEnabled) {
                    runCatching { PushManager.sync(app) }
                    _state.update { it.copy(pushStatuses = PushManager.statuses(app)) }
                }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = e.message ?: "加载设置失败") }
            }
        }
    }

    fun refreshPushStatuses() {
        val app = getApplication<Application>()
        _state.update { it.copy(pushStatuses = PushManager.statuses(app)) }
    }

    fun setPushEnabled(enabled: Boolean) {
        if (_state.value.pushBusy) return
        viewModelScope.launch {
            val app = getApplication<Application>()
            _state.update { it.copy(pushBusy = true, pushMessage = null) }
            try {
                val saved = repo.updatePushEnabled(enabled)
                PushManager.setEnabled(app, enabled)
                if (enabled) {
                    PushManager.sync(app)
                } else {
                    PushManager.unregisterAll(app)
                }
                _state.update {
                    it.copy(
                        pushBusy = false,
                        pushEnabled = saved.pushEnabled,
                        pushStatuses = PushManager.statuses(app),
                        pushMessage = if (enabled) "已开启推送并登记本机设备" else "已关闭推送并注销本机设备",
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(pushBusy = false, pushMessage = e.message ?: "推送设置失败") }
            }
        }
    }

    fun saveAi(update: AiSettingsUpdate) {
        if (_state.value.savingAi) return
        viewModelScope.launch {
            _state.update { it.copy(savingAi = true, aiMessage = null) }
            try {
                val saved = repo.updateAiSettings(update)
                _state.update {
                    it.copy(
                        savingAi = false,
                        ai = saved,
                        aiMessage = "AI 设置已保存",
                        aiMessageIsError = false,
                    )
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        savingAi = false,
                        aiMessage = e.message ?: "保存失败",
                        aiMessageIsError = true,
                    )
                }
            }
        }
    }

    fun testAi(update: AiSettingsUpdate) {
        if (_state.value.testingAi) return
        viewModelScope.launch {
            _state.update { it.copy(testingAi = true, aiMessage = null) }
            try {
                val result = repo.testAiSettings(update)
                _state.update {
                    it.copy(
                        testingAi = false,
                        aiMessage = "连接成功：${result.reply}",
                        aiMessageIsError = false,
                    )
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        testingAi = false,
                        aiMessage = e.message ?: "连接测试失败",
                        aiMessageIsError = true,
                    )
                }
            }
        }
    }
}
