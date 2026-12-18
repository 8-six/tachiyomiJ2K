package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** J2K's MergeSearchController: a global search of [query] whose tapped result merges into the work at this key. */
@Serializable
data class MergeSearchRoute(
    val sourceId: Long,
    val path: String,
    val query: String,
) : NavKey
