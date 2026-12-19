package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** The settings of an extension source or an LNReader plugin, opened from a Browse row's menu. */
@Serializable
data class SourceSettingsRoute(
    val sourceId: Long,
    val name: String,
) : NavKey
