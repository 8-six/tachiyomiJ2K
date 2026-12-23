package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * J2K's global search of [query], from Browse's search or a genre of the details screen. An extension that opens the
 * app for one of its links limits the search to itself with [extensionFilter], its package name.
 */
@Serializable
data class GlobalSearchRoute(
    val query: String,
    val extensionFilter: String? = null,
) : NavKey
