package eu.kanade.tachiyomi.feature.manga.state

/** Trackers that answer from [recommended] and [related]; a tracker id in [failing] fails, as offline with no cache. */
internal class FakeTrackerSuggestions : EntryTrackerSuggestions {
    val trackers = mutableListOf<SuggestionTracker>()
    val recommended = mutableMapOf<Int, List<EntrySuggestion>>()
    val related = mutableListOf<EntrySuggestion>()
    val failing = mutableSetOf<Int>()
    val asked = mutableListOf<String>()
    var isRelationsFailing = false

    override suspend fun trackers(
        work: SuggestedWork,
        isNetworkAllowed: Boolean,
    ): List<SuggestionTracker> = trackers.toList()

    override suspend fun recommendations(
        work: SuggestedWork,
        trackerId: Int,
        isNetworkAllowed: Boolean,
    ): List<EntrySuggestion>? {
        asked += "recommendations $trackerId"

        return if (trackerId in failing) null else recommended[trackerId].orEmpty()
    }

    override suspend fun allRecommendations(
        work: SuggestedWork,
        isNetworkAllowed: Boolean,
    ): List<EntrySuggestion>? {
        asked += "all"

        return trackers.flatMap { tracker -> recommended[tracker.id].orEmpty() }
    }

    override suspend fun relations(
        work: SuggestedWork,
        isNetworkAllowed: Boolean,
    ): List<EntrySuggestion>? {
        asked += "relations"

        return if (isRelationsFailing) null else related.toList()
    }

    companion object {
        fun recommendation(
            title: String,
            trackerId: Int = 2,
            mediaId: Long = title.hashCode().toLong(),
            relation: WorkRelation? = null,
        ): EntrySuggestion =
            EntrySuggestion(
                title = title,
                target = EntrySuggestionTarget.Tracker(trackerId = trackerId, mediaId = mediaId),
                thumbnailUrl = "cover://$title",
                relation = relation,
            )
    }
}
