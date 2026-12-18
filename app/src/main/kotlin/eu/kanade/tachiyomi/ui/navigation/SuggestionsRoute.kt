package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** J2K's suggestions screen of a work, from the arrow of its details screen's row. */
@Serializable
data class SuggestionsRoute(
    val sourceId: Long,
    val path: String,
    val title: String,
    /** The work's source, or null when it is not installed. */
    val sourceName: String?,
) : NavKey
