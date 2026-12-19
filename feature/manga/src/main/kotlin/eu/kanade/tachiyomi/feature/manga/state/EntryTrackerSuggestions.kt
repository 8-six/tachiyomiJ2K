package eu.kanade.tachiyomi.feature.manga.state

/**
 * The trackers' recommendations and relations of a work, cached by the app. Each answer is null when nothing is
 * cached and the network is not allowed or the tracker failed; an empty list when the tracker found nothing.
 */
interface EntryTrackerSuggestions {
    /** The trackers that can recommend works like [work]: the ones it is tracked on, and account-less ones. */
    suspend fun trackers(
        work: SuggestedWork,
        isNetworkAllowed: Boolean,
    ): List<SuggestionTracker>

    suspend fun recommendations(
        work: SuggestedWork,
        trackerId: Int,
        isNetworkAllowed: Boolean,
    ): List<EntrySuggestion>?

    /** Every tracker's recommendations, taken in turn, for the details screen's row. */
    suspend fun allRecommendations(
        work: SuggestedWork,
        isNetworkAllowed: Boolean,
    ): List<EntrySuggestion>?

    /** Sequels, prequels and other related works, ordered as J2K's related row. */
    suspend fun relations(
        work: SuggestedWork,
        isNetworkAllowed: Boolean,
    ): List<EntrySuggestion>?
}
