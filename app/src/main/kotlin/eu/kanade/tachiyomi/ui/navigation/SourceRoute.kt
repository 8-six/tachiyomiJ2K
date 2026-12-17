package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.feature.browse.state.SearchHistoryEntry
import kotlinx.serialization.Serializable

/**
 * A source opened from Browse; [isLatest] is J2K's "Latest" button. [search] opens it on a search instead, from
 * global search or a genre of the details screen.
 */
@Serializable
data class SourceRoute(
    val sourceId: Long,
    val name: String,
    val isLatest: Boolean = false,
    val search: SearchHistoryEntry? = null,
) : NavKey
