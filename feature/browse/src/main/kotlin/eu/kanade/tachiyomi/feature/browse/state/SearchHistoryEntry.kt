package eu.kanade.tachiyomi.feature.browse.state

import kotlinx.serialization.Serializable

/**
 * J2K's remembered search: a recent one, or a saved one when [name] is set. [id] is the time it was made, which also
 * orders the recent list. A saved search shows on [sourceId] only, or on every source when [showOnAllSources] is set.
 */
@Serializable
data class SearchHistoryEntry(
    val id: Long,
    val query: String,
    val filters: List<SavedFilter> = emptyList(),
    val sourceId: Long? = null,
    val name: String? = null,
    // The serial name is J2K's.
    @Suppress("BooleanPropertyNaming")
    val showOnAllSources: Boolean = false,
)
