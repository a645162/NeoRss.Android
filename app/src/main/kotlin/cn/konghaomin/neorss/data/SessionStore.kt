package cn.konghaomin.neorss.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.serialization.json.Json

class SessionStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("neorss_session", Context.MODE_PRIVATE)

    private val json = Json { ignoreUnknownKeys = true }

    var baseUrl: String
        get() = prefs.getString(KEY_BASE_URL, DEFAULT_BASE_URL) ?: DEFAULT_BASE_URL
        set(value) = prefs.edit().putString(KEY_BASE_URL, normalizeBaseUrl(value)).apply()

    var token: String?
        get() = prefs.getString(KEY_TOKEN, null)
        set(value) = prefs.edit().putString(KEY_TOKEN, value).apply()

    var themeMode: String
        get() = prefs.getString(KEY_THEME, "system") ?: "system"
        set(value) = prefs.edit().putString(KEY_THEME, value).apply()

    var cachedUser: User?
        get() {
            val raw = prefs.getString(KEY_USER, null) ?: return null
            return runCatching { json.decodeFromString(User.serializer(), raw) }.getOrNull()
        }
        set(value) = prefs.edit().putString(KEY_USER, value?.let { json.encodeToString(User.serializer(), it) }).apply()

    fun clear() {
        prefs.edit().remove(KEY_TOKEN).remove(KEY_USER).apply()
    }

    companion object {
        const val KEY_BASE_URL = "base_url"
        const val KEY_TOKEN = "token"
        const val KEY_USER = "user"
        const val KEY_THEME = "theme"
        const val DEFAULT_BASE_URL = "https://rss.konghaomin.cn"

        fun normalizeBaseUrl(raw: String): String {
            val trimmed = raw.trim().trimEnd('/')
            if (trimmed.isEmpty()) return DEFAULT_BASE_URL
            return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                trimmed
            } else {
                "https://$trimmed"
            }
        }
    }
}
