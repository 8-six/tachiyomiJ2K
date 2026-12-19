package eu.kanade.tachiyomi.core.track.suggest

import kotlinx.serialization.Serializable

/**
 * A series a tracker recommends for a work, or relates to it when [relation] is set (`prequel`, `sequel`, ... as
 * [TrackSuggestionMerge.relationKind] names them). [mediaId] is 0 when the tracker gives none.
 */
@Serializable
data class TrackSuggestion(
    val syncId: Int,
    val title: String,
    val mediaId: Long = 0,
    val coverUrl: String = "",
    val trackingUrl: String = "",
    val relation: String? = null,
)
