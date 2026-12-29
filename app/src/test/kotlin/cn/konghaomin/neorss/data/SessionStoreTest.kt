package cn.konghaomin.neorss.data

import org.junit.Assert.assertEquals
import org.junit.Test

class SessionStoreTest {
    @Test
    fun normalizesBaseUrl() {
        assertEquals("https://rss.example.com", SessionStore.normalizeBaseUrl(" rss.example.com/ "))
        assertEquals("http://10.0.2.2:8081", SessionStore.normalizeBaseUrl("http://10.0.2.2:8081/"))
        assertEquals(SessionStore.DEFAULT_BASE_URL, SessionStore.normalizeBaseUrl("   "))
    }
}
