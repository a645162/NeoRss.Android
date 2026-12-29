package cn.konghaomin.neorss.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object TimeFormat {
    private fun parse(raw: String?): Date? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.replace(Regex("\\.\\d+"), "")
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ssXX",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd HH:mm:ss",
        )
        for (pattern in patterns) {
            try {
                val format = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                    isLenient = true
                }
                return format.parse(cleaned)
            } catch (_: Exception) {
                // try next pattern
            }
        }
        return null
    }

    fun relative(raw: String?): String {
        val date = parse(raw) ?: return ""
        val diff = System.currentTimeMillis() - date.time
        val minutes = diff / 60_000
        return when {
            minutes < 1 -> "刚刚"
            minutes < 60 -> "${minutes} 分钟前"
            minutes < 60 * 24 -> "${minutes / 60} 小时前"
            minutes < 60 * 24 * 7 -> "${minutes / (60 * 24)} 天前"
            else -> absolute(raw)
        }
    }

    fun absolute(raw: String?): String {
        val date = parse(raw) ?: return raw.orEmpty()
        val format = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        return format.format(date)
    }
}
