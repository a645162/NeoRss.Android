package cn.konghaomin.neorss.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

class TimeFormatTest {
    @Test
    fun relativeFormatsRecentTimestamps() {
        val now = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val tenMinutesAgo = formatUtc(System.currentTimeMillis() - 10 * 60_000)
        assertTrue(TimeFormat.relative(tenMinutesAgo).endsWith("分钟前"))
        val twoHoursAgo = formatUtc(System.currentTimeMillis() - 2 * 3600_000)
        assertTrue(TimeFormat.relative(twoHoursAgo).endsWith("小时前"))
    }

    @Test
    fun absoluteReturnsInputForUnparseable() {
        assertEquals("not-a-date", TimeFormat.absolute("not-a-date"))
    }

    private fun formatUtc(millis: Long): String {
        val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return format.format(java.util.Date(millis))
    }
}
