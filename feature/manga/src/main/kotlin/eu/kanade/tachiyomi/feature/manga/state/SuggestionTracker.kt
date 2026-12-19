package eu.kanade.tachiyomi.feature.manga.state

/** A tracker that can recommend works, by its id and display name. */
data class SuggestionTracker(
    val id: Int,
    val name: String,
)
