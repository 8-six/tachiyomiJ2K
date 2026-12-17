package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** A source opened from Browse; [isLatest] is J2K's "Latest" button. */
@Serializable
data class SourceRoute(
    val sourceId: Long,
    val name: String,
    val isLatest: Boolean = false,
) : NavKey
