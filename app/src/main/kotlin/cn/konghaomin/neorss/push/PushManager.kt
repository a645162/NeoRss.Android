package cn.konghaomin.neorss.push

import android.content.Context
import android.os.Build
import cn.konghaomin.neorss.AppGraph
import cn.konghaomin.neorss.BuildConfig

/**
 * Coordinates push token registration with the NeoRss server.
 *
 * Everything here is short-lived and system-push driven (FCM / vendor
 * channels): the app never keeps a background service, long-lived socket,
 * polling loop or wake lock, so it is fully compatible with Android's
 * cached-app freezer, Doze and App Standby buckets.
 */
object PushManager {
    private const val PREFS = "neorss_push"
    private const val KEY_ENABLED = "enabled"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun init(context: Context) {
        Notifier.ensureChannels(context)
    }

    fun isEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_ENABLED, true)

    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun providers(context: Context): List<PushProvider> {
        val list = mutableListOf<PushProvider>(FcmPushProvider(), JPushPushProvider())
        if (BuildConfig.DEBUG) list += DebugPushProvider()
        return list
    }

    private fun deviceName(): String =
        listOf(Build.MANUFACTURER, Build.MODEL).filter { it.isNotBlank() }.joinToString(" ").trim()

    /** Registers the current tokens of all configured providers with the server. */
    suspend fun sync(context: Context) {
        if (!isEnabled(context)) return
        if (AppGraph.session.token.isNullOrEmpty()) return
        for (provider in providers(context)) {
            if (!provider.isConfigured(context)) continue
            val token = runCatching { provider.getToken(context) }.getOrNull() ?: continue
            val stored = prefs(context).getString("token_${provider.id}", null)
            if (stored == token) continue
            runCatching { AppGraph.repo.registerPushDevice(provider.id, token, deviceName()) }
                .onSuccess { prefs(context).edit().putString("token_${provider.id}", token).apply() }
        }
    }

    suspend fun onTokenRefreshed(context: Context, providerId: String, token: String) {
        if (!isEnabled(context) || AppGraph.session.token.isNullOrEmpty()) return
        runCatching { AppGraph.repo.registerPushDevice(providerId, token, deviceName()) }
            .onSuccess { prefs(context).edit().putString("token_$providerId", token).apply() }
    }

    /** Removes this device's tokens from the server (logout / notifications off). */
    suspend fun unregisterAll(context: Context) {
        for (provider in providers(context)) {
            val stored = prefs(context).getString("token_${provider.id}", null) ?: continue
            runCatching { AppGraph.repo.unregisterPushDevice(stored) }
            prefs(context).edit().remove("token_${provider.id}").apply()
        }
    }

    fun statuses(context: Context): List<PushProviderStatus> = providers(context).map { provider ->
        val stored = prefs(context).getString("token_${provider.id}", null)
        PushProviderStatus(
            provider = provider.id,
            label = provider.label,
            configured = provider.isConfigured(context),
            registered = !stored.isNullOrBlank(),
            detail = when {
                !provider.isConfigured(context) -> "未配置"
                stored.isNullOrBlank() -> "已配置，待注册"
                else -> "已注册 · ${stored.take(8)}…"
            },
        )
    }
}
