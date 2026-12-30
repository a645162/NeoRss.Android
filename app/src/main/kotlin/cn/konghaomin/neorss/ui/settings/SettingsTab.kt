package cn.konghaomin.rss.ui.settings

import android.Manifest
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cn.konghaomin.rss.BuildConfig
import cn.konghaomin.rss.push.Notifier
import androidx.compose.ui.platform.LocalContext
import cn.konghaomin.rss.data.AiSettings
import cn.konghaomin.rss.data.AiSettingsUpdate
import cn.konghaomin.rss.ui.AppViewModel
import cn.konghaomin.rss.ui.SessionState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsTab(
    vm: SettingsViewModel,
    appVm: AppViewModel,
    modifier: Modifier = Modifier,
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val session by appVm.session.collectAsStateWithLifecycle()
    val themeMode by appVm.themeMode.collectAsStateWithLifecycle()
    val user = (session as? SessionState.LoggedIn)?.user
    val scope = rememberCoroutineScope()
    var loggingOut by rememberSaveable { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("设置", fontWeight = FontWeight.Bold) },
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 账号
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = user?.displayName?.takeIf { it.isNotBlank() } ?: user?.email.orEmpty(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.testTag("settings_user"),
                        )
                        if (user?.isAdmin == true) {
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            ) {
                                Text(
                                    text = "管理员",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = user?.email.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "服务器：${appVm.serverUrl()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("settings_server"),
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            if (!loggingOut) {
                                loggingOut = true
                                appVm.logout()
                            }
                        },
                        modifier = Modifier.testTag("settings_logout"),
                    ) {
                        Text("退出登录")
                    }
                }
            }

            // 外观
            Text("外观", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            val themes = listOf("system" to "跟随系统", "light" to "浅色", "dark" to "深色")
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                themes.forEachIndexed { index, (key, label) ->
                    SegmentedButton(
                        selected = themeMode == key,
                        onClick = { appVm.setThemeMode(key) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = themes.size),
                        modifier = Modifier.testTag("theme_$key"),
                    ) {
                        Text(label)
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            // 通知与推送
            Text("通知与推送", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                text = "通过系统推送通道送达（FCM / 厂商通道），不驻留后台、不轮询，兼容墓碑机制与 Doze；手动刷新时以 Android 16 Live Updates 展示进度。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ToggleRow("新文章推送", state.pushEnabled, "push_enabled") { vm.setPushEnabled(it) }
            val context = LocalContext.current
            var canNotify by remember { mutableStateOf(Notifier.canPostNotifications(context)) }
            val permissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission(),
            ) { granted ->
                canNotify = Notifier.canPostNotifications(context)
                if (granted) vm.refreshPushStatuses()
            }
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        canNotify = Notifier.canPostNotifications(context)
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }
            if (canNotify) {
                Text(
                    text = "通知权限已授予",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("push_permission_granted"),
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        modifier = Modifier.testTag("push_request_permission"),
                    ) { Text("授予通知权限") }
                    TextButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.fromParts("package", context.packageName, null)
                                    },
                                )
                            }
                        },
                    ) { Text("系统设置") }
                }
            }
            state.pushStatuses.forEach { status ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = status.label,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = status.detail,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (status.registered) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("push_status_${status.provider}"),
                    )
                }
            }
            val pushMessage = state.pushMessage
            AnimatedVisibility(
                visible = pushMessage != null,
                enter = expandVertically(tween(260, easing = FastOutSlowInEasing)) + fadeIn(tween(200)),
                exit = shrinkVertically(tween(200, easing = FastOutSlowInEasing)) + fadeOut(tween(140)),
            ) {
                Text(
                    text = pushMessage.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("push_message"),
                )
            }
            if (BuildConfig.DEBUG) {
                TextButton(
                    onClick = {
                        Notifier.showEntryNotification(
                            context = context,
                            title = "NeoRss 测试通知",
                            body = "点击这条通知可跳转到文章阅读页（Debug 通道）",
                            entryId = 1L,
                            feedId = null,
                        )
                    },
                    modifier = Modifier.testTag("push_test_notify"),
                ) { Text("发送测试通知（Debug）") }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            // AI 设置
            Text("AI 大模型", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                text = "调用服务端配置的 OpenAI 兼容模型，用于文章摘要、标签、相关度打分与语义检索。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            val aiError = state.error
            AnimatedContent(
                targetState = when {
                    state.loading -> 0
                    aiError != null -> 1
                    else -> 2
                },
                transitionSpec = {
                    (fadeIn(tween(280, delayMillis = 40)) + scaleIn(tween(320, easing = FastOutSlowInEasing), initialScale = 0.985f)) togetherWith
                        fadeOut(tween(160))
                },
                label = "aiSettingsSection",
            ) { section ->
                when (section) {
                    0 -> Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    }

                    1 -> Column {
                        Text(
                            text = aiError.orEmpty(),
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.testTag("settings_ai_error"),
                        )
                        OutlinedButton(onClick = { vm.load() }) { Text("重试") }
                    }

                    else -> AiSettingsForm(
                        ai = state.ai,
                        saving = state.savingAi,
                        testing = state.testingAi,
                        message = state.aiMessage,
                        messageIsError = state.aiMessageIsError,
                        onSave = { vm.saveAi(it) },
                        onTest = { vm.testAi(it) },
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun AiSettingsForm(
    ai: AiSettings,
    saving: Boolean,
    testing: Boolean,
    message: String?,
    messageIsError: Boolean,
    onSave: (AiSettingsUpdate) -> Unit,
    onTest: (AiSettingsUpdate) -> Unit,
) {
    var enabled by rememberSaveable(ai.enabled) { mutableStateOf(ai.enabled) }
    var baseUrl by rememberSaveable(ai.baseUrl) { mutableStateOf(ai.baseUrl) }
    var apiKey by rememberSaveable { mutableStateOf("") }
    var model by rememberSaveable(ai.model) { mutableStateOf(ai.model) }
    var summaryLanguage by rememberSaveable(ai.summaryLanguage) { mutableStateOf(ai.summaryLanguage) }
    var embeddingModel by rememberSaveable(ai.embeddingModel) { mutableStateOf(ai.embeddingModel) }
    var summaryPrompt by rememberSaveable(ai.summaryPrompt) { mutableStateOf(ai.summaryPrompt) }
    var filterPrompt by rememberSaveable(ai.filterPrompt) { mutableStateOf(ai.filterPrompt) }
    var autoSummary by rememberSaveable(ai.autoSummary) { mutableStateOf(ai.autoSummary) }
    var autoFilter by rememberSaveable(ai.autoFilter) { mutableStateOf(ai.autoFilter) }
    var autoEmbed by rememberSaveable(ai.autoEmbed) { mutableStateOf(ai.autoEmbed) }
    var minRelevance by rememberSaveable(ai.minRelevance) { mutableStateOf(ai.minRelevance.toFloat()) }

    fun buildUpdate(clearKey: Boolean = false): AiSettingsUpdate = AiSettingsUpdate(
        enabled = enabled,
        baseUrl = baseUrl.trim(),
        model = model.trim(),
        summaryPrompt = summaryPrompt,
        filterPrompt = filterPrompt,
        autoSummary = autoSummary,
        autoFilter = autoFilter,
        summaryLanguage = summaryLanguage.trim(),
        minRelevance = minRelevance.toDouble(),
        embeddingModel = embeddingModel.trim(),
        autoEmbed = autoEmbed,
        apiKey = apiKey.takeIf { it.isNotEmpty() },
        clearApiKey = clearKey,
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ToggleRow("启用 AI 分析", enabled, "ai_enabled") { enabled = it }
        OutlinedTextField(
            value = baseUrl,
            onValueChange = { baseUrl = it },
            label = { Text("API Base URL（OpenAI 兼容）") },
            placeholder = { Text("https://api.openai.com/v1") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_base_url"),
        )
        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it },
            label = { Text("API Key") },
            placeholder = { Text(if (ai.hasApiKey) "已保存（留空保持不变）" else "输入 API Key") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_api_key"),
        )
        OutlinedTextField(
            value = model,
            onValueChange = { model = it },
            label = { Text("对话模型") },
            placeholder = { Text("如 gpt-4o-mini / qwen2.5:7b") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_model"),
        )
        OutlinedTextField(
            value = summaryLanguage,
            onValueChange = { summaryLanguage = it },
            label = { Text("摘要语言") },
            placeholder = { Text("如 中文 / English") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_summary_language"),
        )
        OutlinedTextField(
            value = embeddingModel,
            onValueChange = { embeddingModel = it },
            label = { Text("Embedding 模型（语义搜索）") },
            placeholder = { Text("如 text-embedding-3-small，留空关闭语义搜索") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_embedding_model"),
        )
        Column {
            Text(
                text = "最低相关度：${minRelevance.toInt()}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Slider(
                value = minRelevance,
                onValueChange = { minRelevance = it },
                valueRange = 0f..100f,
                steps = 19,
                modifier = Modifier.testTag("ai_min_relevance"),
            )
        }
        ToggleRow("自动摘要新文章", autoSummary, "ai_auto_summary") { autoSummary = it }
        ToggleRow("自动过滤低相关文章", autoFilter, "ai_auto_filter") { autoFilter = it }
        ToggleRow("自动向量化（语义搜索）", autoEmbed, "ai_auto_embed") { autoEmbed = it }
        OutlinedTextField(
            value = summaryPrompt,
            onValueChange = { summaryPrompt = it },
            label = { Text("摘要 Prompt") },
            minLines = 2,
            maxLines = 5,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_summary_prompt"),
        )
        OutlinedTextField(
            value = filterPrompt,
            onValueChange = { filterPrompt = it },
            label = { Text("相关性过滤 Prompt") },
            minLines = 2,
            maxLines = 5,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_filter_prompt"),
        )

        AnimatedVisibility(
            visible = message != null,
            enter = expandVertically(tween(260, easing = FastOutSlowInEasing)) + fadeIn(tween(200)),
            exit = shrinkVertically(tween(200, easing = FastOutSlowInEasing)) + fadeOut(tween(140)),
        ) {
            Text(
                text = message.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = if (messageIsError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("ai_message"),
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Button(
                onClick = {
                    onSave(buildUpdate())
                    apiKey = ""
                },
                enabled = !saving,
                modifier = Modifier.testTag("ai_save"),
            ) {
                AnimatedContent(
                    targetState = saving,
                    transitionSpec = {
                        (fadeIn(tween(160)) + scaleIn(tween(220, easing = FastOutSlowInEasing), initialScale = 0.7f)) togetherWith
                            (fadeOut(tween(110)) + scaleOut(tween(140), targetScale = 0.7f))
                    },
                    label = "aiSaveButton",
                ) { isSaving ->
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Text("保存")
                    }
                }
            }
            OutlinedButton(
                onClick = { onTest(buildUpdate()) },
                enabled = !testing,
                modifier = Modifier.testTag("ai_test"),
            ) {
                AnimatedContent(
                    targetState = testing,
                    transitionSpec = {
                        (fadeIn(tween(160)) + scaleIn(tween(220, easing = FastOutSlowInEasing), initialScale = 0.7f)) togetherWith
                            (fadeOut(tween(110)) + scaleOut(tween(140), targetScale = 0.7f))
                    },
                    label = "aiTestButton",
                ) { isTesting ->
                    if (isTesting) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Text("测试连接")
                    }
                }
            }
            if (ai.hasApiKey) {
                TextButton(
                    onClick = {
                        onSave(buildUpdate(clearKey = true))
                        apiKey = ""
                    },
                    enabled = !saving,
                    modifier = Modifier.testTag("ai_clear_key"),
                ) { Text("清除 Key") }
            }
        }
        Text(
            text = "NeoRss Android 0.3.0",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, tag: String, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange, modifier = Modifier.testTag(tag))
    }
}
