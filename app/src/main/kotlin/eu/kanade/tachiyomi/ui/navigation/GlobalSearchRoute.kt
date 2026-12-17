package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** J2K's global search of [query], from Browse's search or a genre of the details screen. */
@Serializable
data class GlobalSearchRoute(
    val query: String,
) : NavKey
