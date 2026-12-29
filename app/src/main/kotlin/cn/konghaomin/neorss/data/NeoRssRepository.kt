package cn.konghaomin.neorss.data

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.serialization.builtins.ListSerializer

class NeoRssRepository(private val session: SessionStore) {
    private val api = NeoRssApi(session)

    private val _entryUpdates = MutableSharedFlow<Entry>(extraBufferCapacity = 32)
    val entryUpdates = _entryUpdates.asSharedFlow()

    private fun emitUpdate(entry: Entry) {
        _entryUpdates.tryEmit(entry)
    }

    suspend fun login(baseUrl: String, email: String, password: String): AuthResponse {
        val normalized = SessionStore.normalizeBaseUrl(baseUrl)
        val body = api.json.encodeToString(LoginRequest.serializer(), LoginRequest(email.trim(), password))
        val result = api.post(normalized, "/api/auth/login", null, body, AuthResponse.serializer())
        session.baseUrl = normalized
        session.token = result.token
        return result
    }

    suspend fun me(): User = api.getWithToken("/api/auth/me", User.serializer())

    suspend fun logout() {
        try {
            api.postNoContent("/api/auth/logout")
        } finally {
            session.clear()
        }
    }

    suspend fun counts(): Counts = api.getWithToken("/api/counts", Counts.serializer())

    suspend fun entries(
        stream: String = "all",
        query: String = "",
        limit: Int = 50,
        offset: Int = 0,
    ): EntriesPage {
        val params = buildString {
            append("/api/entries?stream=").append(encodeQuery(stream))
            if (query.isNotBlank()) append("&q=").append(encodeQuery(query))
            append("&limit=").append(limit)
            append("&offset=").append(offset)
        }
        return api.getWithToken(params, EntriesPage.serializer())
    }

    suspend fun entry(id: Long): Entry = api.getWithToken("/api/entries/$id", Entry.serializer())

    suspend fun patchEntry(id: Long, isRead: Boolean? = null, isStarred: Boolean? = null): Entry {
        val updated = api.patchWithToken(
            "/api/entries/$id",
            PatchEntryRequest.serializer(),
            PatchEntryRequest(isRead = isRead, isStarred = isStarred),
            Entry.serializer(),
        )
        emitUpdate(updated)
        return updated
    }

    suspend fun markAllRead(stream: String): UpdatedCount = api.postWithToken(
        "/api/entries/mark-all-read",
        MarkAllRequest.serializer(),
        MarkAllRequest(stream),
        UpdatedCount.serializer(),
    )

    suspend fun semanticSearch(query: String, limit: Int = 30): SemanticResult =
        api.getWithToken(
            "/api/search/semantic?q=${encodeQuery(query)}&limit=$limit",
            SemanticResult.serializer(),
        )

    suspend fun folders(): FoldersResponse = api.getWithToken("/api/folders", FoldersResponse.serializer())

    suspend fun feeds(): List<Feed> =
        api.getWithToken("/api/feeds", ListSerializer(Feed.serializer()))

    suspend fun addFeed(url: String, folder: String?): Feed = api.postWithToken(
        "/api/feeds",
        api.json.encodeToString(CreateFeedRequest.serializer(), CreateFeedRequest(url.trim(), folder?.trim()?.takeIf { it.isNotEmpty() })),
        Feed.serializer(),
    )

    suspend fun deleteFeed(id: Long) {
        api.deleteWithToken("/api/feeds/$id")
    }

    suspend fun refreshFeed(id: Long): RefreshReport = api.postWithToken(
        "/api/feeds/$id/refresh",
        null,
        RefreshReport.serializer(),
    )

    suspend fun refreshAllFeeds(): UpdatedCount = api.postWithToken(
        "/api/feeds/refresh",
        null,
        UpdatedCount.serializer(),
    )

    suspend fun markFeedRead(id: Long) {
        api.postNoContent("/api/feeds/$id/mark-all-as-read")
    }

    suspend fun settings(): UserSettings = api.getWithToken("/api/settings", UserSettings.serializer())

    suspend fun updateTheme(theme: String): UserSettings = api.putWithToken(
        "/api/settings",
        PatchSettingsRequest.serializer(),
        PatchSettingsRequest(theme = theme),
        UserSettings.serializer(),
    )

    suspend fun updatePushEnabled(enabled: Boolean): UserSettings = api.putWithToken(
        "/api/settings",
        PatchSettingsRequest.serializer(),
        PatchSettingsRequest(pushEnabled = enabled),
        UserSettings.serializer(),
    )

    suspend fun registerPushDevice(provider: String, token: String, deviceName: String): OkResponse =
        api.postWithToken(
            "/api/push/devices",
            api.json.encodeToString(
                PushDeviceRequest.serializer(),
                PushDeviceRequest(provider = provider, token = token, deviceName = deviceName),
            ),
            OkResponse.serializer(),
        )

    suspend fun unregisterPushDevice(token: String) {
        api.deleteWithToken("/api/push/devices?token=${encodeQuery(token)}")
    }

    suspend fun aiSettings(): AiSettings = api.getWithToken("/api/ai/settings", AiSettings.serializer())

    suspend fun updateAiSettings(update: AiSettingsUpdate): AiSettings = api.putWithToken(
        "/api/ai/settings",
        AiSettingsUpdate.serializer(),
        update,
        AiSettings.serializer(),
        strict = true,
    )

    private val strictJson = kotlinx.serialization.json.Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    suspend fun testAiSettings(update: AiSettingsUpdate): AiTestResult = api.postWithToken(
        "/api/ai/test",
        strictJson.encodeToString(AiSettingsUpdate.serializer(), update),
        AiTestResult.serializer(),
    )

    suspend fun analyzeEntry(id: Long): Entry {
        val updated = api.postWithToken("/api/entries/$id/analyze", null, Entry.serializer())
        emitUpdate(updated)
        return updated
    }

    private fun encodeQuery(value: String): String =
        java.net.URLEncoder.encode(value, "UTF-8").replace("+", "%20")
}
