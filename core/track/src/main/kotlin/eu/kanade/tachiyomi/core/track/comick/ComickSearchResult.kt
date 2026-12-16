package eu.kanade.tachiyomi.core.track.comick

import kotlinx.serialization.Serializable

/** The titles a search found. */
@Serializable
internal data class ComickSearchResult(
    val data: List<ComickSearchItem>,
)
