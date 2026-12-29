package cn.konghaomin.neorss.push

import android.content.Context
import android.os.Build
import cn.konghaomin.neorss.BuildConfig
import cn.jpush.android.api.JPushInterface
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.UUID
import kotlin.coroutines.resume

data class PushToken(val provider: String, val token: String)

data class PushProviderStatus(
    val provider: String,
    val label: String,
    val configured: Boolean,
    val registered: Boolean,
    val detail: String,
)

interface PushProvider {
    val id: String
    val label: String

    /** Whether the SDK for this channel is configured in this build. */
    fun isConfigured(context: Context): Boolean

    suspend fun getToken(context: Context): String?
}

/**
 * Google Play services channel via Firebase Cloud Messaging. Active when
 * google-services.json is supplied at build time (FirebaseApp auto-initializes).
 */
class FcmPushProvider : PushProvider {
    override val id = "fcm"
    override val label = "Google Play 服务 (FCM)"

    override fun isConfigured(context: Context): Boolean =
        runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)

    override suspend fun getToken(context: Context): String? {
        if (!isConfigured(context)) return null
        return runCatching {
            suspendCancellableCoroutine { cont ->
                FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                    if (task.isSuccessful) cont.resume(task.result) else cont.resume(null)
                }
            }
        }.getOrNull()?.takeIf { it.isNotBlank() }
    }
}

/**
 * JPush unified channel: one SDK that routes notifications through Huawei,
 * Honor, Xiaomi, OPPO, vivo, Meizu and FCM system push channels. Enabled when
 * the maintainer passes `-Pneorss.jpush.appKey=...` at build time.
 */
class JPushPushProvider : PushProvider {
    override val id = "jpush"
    override val label = "极光推送（厂商统一通道）"

    override fun isConfigured(context: Context): Boolean = BuildConfig.JPUSH_APPKEY.isNotBlank()

    override suspend fun getToken(context: Context): String? {
        if (!isConfigured(context)) return null
        repeat(5) { attempt ->
            val registrationId = runCatching { JPushInterface.getRegistrationID(context) }.getOrNull()
            if (!registrationId.isNullOrBlank()) return registrationId
            if (attempt < 4) kotlinx.coroutines.delay(1000)
        }
        return null
    }
}

/**
 * Debug-only loopback channel used to verify registration, delivery and deep
 * links on emulators without Play services or vendor push credentials.
 */
class DebugPushProvider : PushProvider {
    override val id = "debug"
    override val label = "调试通道 (Debug)"

    override fun isConfigured(context: Context): Boolean = BuildConfig.DEBUG

    override suspend fun getToken(context: Context): String? {
        if (!isConfigured(context)) return null
        val prefs = context.applicationContext.getSharedPreferences("neorss_push_debug", Context.MODE_PRIVATE)
        val existing = prefs.getString("token", null)
        if (!existing.isNullOrBlank()) return existing
        val created = "debug-${Build.MODEL.ifBlank { "device" }}-${UUID.randomUUID()}"
        prefs.edit().putString("token", created).apply()
        return created
    }
}
