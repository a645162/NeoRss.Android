package cn.konghaomin.rss

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable data object HomeRoute : NavKey

@Serializable data class ReaderRoute(val entryId: Long) : NavKey
