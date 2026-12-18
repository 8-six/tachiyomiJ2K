package eu.kanade.tachiyomi.core.track.suggest

import eu.kanade.tachiyomi.core.track.TrackRelation
import eu.kanade.tachiyomi.core.track.TrackSearch

/** J2K's `SuggestionsLoader`: what the trackers found, without the work itself, repeats or more than a row holds. */
object TrackSuggestionMerge {
    const val MAX_SUGGESTIONS = 30

    // J2K's order of the related row: what comes before, after, then around the work.
    private val RelationOrder =
        listOf("prequel", "sequel", "parent", "side_story", "spin_off", "alternative", "adaptation")

    /** A title compared by its letters and digits only, so case and punctuation don't make a repeat. */
    fun normalized(title: String): String = title.lowercase().filter(Char::isLetterOrDigit)

    /** AniList's `SIDE_STORY`, MangaBaka's `side_story` and its `series` (the main story) under one name. */
    fun relationKind(kind: String): String {
        val key = kind.lowercase().replace(oldChar = '-', newChar = '_')

        return if (key == "series") "parent" else key
    }

    /** One tracker's recommendations, in its order, without [workTitles] and repeats. */
    fun recommendations(
        workTitles: List<String>,
        found: List<TrackSearch>,
    ): List<TrackSuggestion> {
        val seen = workTitles.mapTo(HashSet(), ::normalized)

        return found
            .asSequence()
            .filter { result -> seen.add(normalized(result.track.title)) }
            .take(MAX_SUGGESTIONS)
            .map { result -> result.toSuggestion() }
            .toList()
    }

    /** Takes from each list in turn, so no single tracker fills the row, skipping titles already taken. */
    fun interleave(lists: List<List<TrackSuggestion>>): List<TrackSuggestion> {
        val seen = HashSet<String>()
        val longest = lists.maxOfOrNull { list -> list.size } ?: 0

        return (0 until longest)
            .asSequence()
            .flatMap { index -> lists.asSequence().mapNotNull { list -> list.getOrNull(index) } }
            .filter { suggestion -> seen.add(normalized(suggestion.title)) }
            .take(MAX_SUGGESTIONS)
            .toList()
    }

    /** The related series of every tracker, prequels first in J2K's order, without [workTitles] and repeats. */
    fun relations(
        workTitles: List<String>,
        found: List<List<TrackRelation>>,
    ): List<TrackSuggestion> {
        val seen = workTitles.mapTo(HashSet(), ::normalized)

        return found
            .asSequence()
            .flatten()
            .map { relation -> relation.copy(kind = relationKind(relation.kind)) }
            .sortedBy { relation -> RelationOrder.indexOf(relation.kind).takeIf { it >= 0 } ?: RelationOrder.size }
            .filter { relation -> seen.add(normalized(relation.title)) }
            .take(MAX_SUGGESTIONS)
            .map { relation -> relation.toSuggestion() }
            .toList()
    }

    private fun TrackSearch.toSuggestion(): TrackSuggestion =
        TrackSuggestion(
            syncId = track.syncId,
            title = track.title,
            mediaId = track.mediaId,
            coverUrl = coverUrl,
            trackingUrl = track.trackingUrl,
        )

    private fun TrackRelation.toSuggestion(): TrackSuggestion =
        TrackSuggestion(
            syncId = syncId,
            title = title,
            mediaId = mediaId,
            coverUrl = coverUrl,
            trackingUrl = trackingUrl,
            relation = kind,
        )
}
