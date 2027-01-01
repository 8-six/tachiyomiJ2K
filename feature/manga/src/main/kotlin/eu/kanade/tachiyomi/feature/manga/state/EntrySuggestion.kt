package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable

/** A work suggested on the details screen: found in the work's source, or recommended or related by a tracker. */
@Immutable
data class EntrySuggestion(
    val title: String,
    val target: EntrySuggestionTarget,
    val thumbnailUrl: String? = null,
    /** How a related work follows from this one; null for a suggestion. */
    val relation: WorkRelation? = null,
    /** Set from the library as the row shows, so the card can say the work is already there. */
    val isInLibrary: Boolean = false,
    /** The JSON object the work's extension keeps with it, if it sent one. */
    val memo: String? = null,
) {
    /** A key that tells cards apart in a row. */
    val id: String
        get() =
            when (target) {
                is EntrySuggestionTarget.Work -> "work:${target.key.sourceId}:${target.key.path}"
                is EntrySuggestionTarget.Tracker -> "tracker:${target.trackerId}:${target.mediaId}:$title"
            }
}
