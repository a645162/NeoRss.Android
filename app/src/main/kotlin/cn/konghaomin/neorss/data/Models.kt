package cn.konghaomin.neorss.data

import kotlinx.serialization.Serializable

@Serializable
data class User(
    val id: String = "",
    val email: String = "",
    val displayName: String? = null,
    val isAdmin: Boolean = false,
    val createdAt: String? = null,
)

@Serializable
data class AuthResponse(val token: String, val user: User)

@Serializable
data class LoginRequest(val email: String, val password: String)

@Serializable
data class ErrorResponse(val error: String? = null)

@Serializable
data class Feed(
    val id: Long,
    val url: String = "",
    val siteUrl: String? = null,
    val title: String = "",
    val description: String? = null,
    val iconUrl: String? = null,
    val folder: String = "",
    val folderId: String? = null,
    val position: Int = 0,
    val lastFetchedAt: String? = null,
    val lastError: String? = null,
    val errorCount: Int = 0,
    val fetchIntervalSecs: Int = 0,
    val randomInterval: Boolean = true,
    val maxEntries: Int = -1,
    val isActive: Boolean = true,
    val unread: Long = 0,
    val total: Long = 0,
)

@Serializable
data class Entry(
    val id: Long,
    val feedId: Long = 0,
    val guid: String = "",
    val title: String = "",
    val author: String? = null,
    val url: String? = null,
    val contentHtml: String = "",
    val summary: String = "",
    val publishedAt: String = "",
    val fetchedAt: String = "",
    val isRead: Boolean = false,
    val isStarred: Boolean = false,
    val stateUpdatedAt: String? = null,
    val aiSummary: String? = null,
    val aiTags: List<String> = emptyList(),
    val aiScore: Double? = null,
    val aiAnalyzedAt: String? = null,
    val aiFiltered: Boolean = false,
    val feedTitle: String = "",
    val feedIcon: String? = null,
    val folder: String = "",
    val feedSiteUrl: String? = null,
    val feedUrl: String? = null,
)

@Serializable
data class EntriesPage(
    val entries: List<Entry> = emptyList(),
    val hasMore: Boolean = false,
    val offset: Int = 0,
    val limit: Int = 50,
)

@Serializable
data class Counts(
    val total: Long = 0,
    val unread: Long = 0,
    val starred: Long = 0,
    val feeds: Long = 0,
)

@Serializable
data class Folder(
    val id: String,
    val name: String,
    val path: String = "",
    val parentId: String? = null,
    val depth: Int = 1,
    val position: Int = 0,
    val unread: Long = 0,
    val total: Long = 0,
)

@Serializable
data class FoldersResponse(
    val maxDepth: Int = 0,
    val folders: List<Folder> = emptyList(),
)

@Serializable
data class UserSettings(
    val theme: String = "system",
    val markReadOnOpen: Boolean = true,
    val refreshIntervalSecs: Int = 1800,
    val showAiOnly: Boolean = false,
    val pushEnabled: Boolean = true,
)

@Serializable
data class AiSettings(
    val enabled: Boolean = false,
    val baseUrl: String = "",
    val apiKey: String = "",
    val model: String = "",
    val summaryPrompt: String = "",
    val filterPrompt: String = "",
    val autoSummary: Boolean = false,
    val autoFilter: Boolean = false,
    val summaryLanguage: String = "",
    val minRelevance: Double = 50.0,
    val embeddingModel: String = "",
    val autoEmbed: Boolean = false,
    val hasApiKey: Boolean = false,
)

@Serializable
data class AiSettingsUpdate(
    val enabled: Boolean,
    val baseUrl: String,
    val model: String,
    val summaryPrompt: String,
    val filterPrompt: String,
    val autoSummary: Boolean,
    val autoFilter: Boolean,
    val summaryLanguage: String,
    val minRelevance: Double,
    val embeddingModel: String,
    val autoEmbed: Boolean,
    val apiKey: String? = null,
    val clearApiKey: Boolean = false,
)

@Serializable
data class AiTestResult(val ok: Boolean = false, val reply: String = "")

@Serializable
data class SemanticResult(val entries: List<Entry> = emptyList(), val model: String = "")

@Serializable
data class UpdatedCount(val updated: Long = 0)

@Serializable
data class RefreshReport(
    val feedId: Long = 0,
    val newEntries: Long = 0,
    val totalEntries: Long = 0,
    val notModified: Boolean = false,
    val title: String = "",
)

@Serializable
data class PatchEntryRequest(val isRead: Boolean? = null, val isStarred: Boolean? = null)

@Serializable
data class BulkRequest(val ids: List<Long>, val action: String)

@Serializable
data class MarkAllRequest(val stream: String)

@Serializable
data class CreateFeedRequest(val url: String, val folder: String? = null)

@Serializable
data class PatchSettingsRequest(val theme: String? = null, val pushEnabled: Boolean? = null)

@Serializable
data class PushDeviceRequest(
    val platform: String = "android",
    val provider: String,
    val token: String,
    val deviceName: String = "",
)

@Serializable
data class OkResponse(val ok: Boolean = true)
