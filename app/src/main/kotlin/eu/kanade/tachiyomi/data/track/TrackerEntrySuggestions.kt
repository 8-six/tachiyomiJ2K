package eu.kanade.tachiyomi.data.track

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.track.suggest.TrackSuggestion
import eu.kanade.tachiyomi.core.track.suggest.TrackSuggestionWork
import eu.kanade.tachiyomi.core.track.suggest.TrackSuggestionsRepository
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestion
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestionTarget
import eu.kanade.tachiyomi.feature.manga.state.EntryTrackerSuggestions
import eu.kanade.tachiyomi.feature.manga.state.SuggestedWork
import eu.kanade.tachiyomi.feature.manga.state.SuggestionTracker
import eu.kanade.tachiyomi.feature.manga.state.WorkRelation

/** The details screen's tracker suggestions, read through the app's cached repository. */
@Inject
@ContributesBinding(AppScope::class)
class TrackerEntrySuggestions(
    private val repository: TrackSuggestionsRepository,
) : EntryTrackerSuggestions {
    override suspend fun trackers(
        work: SuggestedWork,
        isNetworkAllowed: Boolean,
    ): List<SuggestionTracker> =
        repository
            .recommenders(work = work.toTrackWork(), isNetworkAllowed = isNetworkAllowed)
            .map { service -> SuggestionTracker(id = service.id, name = service.name) }

    override suspend fun recommendations(
        work: SuggestedWork,
        trackerId: Int,
        isNetworkAllowed: Boolean,
    ): List<EntrySuggestion>? =
        repository
            .recommendations(work = work.toTrackWork(), syncId = trackerId, isNetworkAllowed = isNetworkAllowed)
            ?.map(::toEntrySuggestion)

    override suspend fun allRecommendations(
        work: SuggestedWork,
        isNetworkAllowed: Boolean,
    ): List<EntrySuggestion>? =
        repository
            .allRecommendations(work = work.toTrackWork(), isNetworkAllowed = isNetworkAllowed)
            ?.map(::toEntrySuggestion)

    override suspend fun relations(
        work: SuggestedWork,
        isNetworkAllowed: Boolean,
    ): List<EntrySuggestion>? =
        repository
            .relations(work = work.toTrackWork(), isNetworkAllowed = isNetworkAllowed)
            ?.map(::toEntrySuggestion)

    companion object {
        fun toEntrySuggestion(suggestion: TrackSuggestion): EntrySuggestion =
            EntrySuggestion(
                title = suggestion.title,
                target = EntrySuggestionTarget.Tracker(trackerId = suggestion.syncId, mediaId = suggestion.mediaId),
                thumbnailUrl = suggestion.coverUrl.ifBlank { null },
                relation = suggestion.relation?.let(::workRelation),
            )

        /** The relation kinds the merge keeps, as J2K labels them; any other kind reads as related. */
        fun workRelation(kind: String): WorkRelation =
            when (kind) {
                "prequel" -> WorkRelation.PREQUEL
                "sequel" -> WorkRelation.SEQUEL
                "parent" -> WorkRelation.PARENT
                "side_story" -> WorkRelation.SIDE_STORY
                "spin_off" -> WorkRelation.SPIN_OFF
                "alternative" -> WorkRelation.ALTERNATIVE
                "adaptation" -> WorkRelation.ADAPTATION
                else -> WorkRelation.OTHER
            }
    }
}

private fun SuggestedWork.toTrackWork(): TrackSuggestionWork =
    TrackSuggestionWork(key = key, titles = titles, isLocal = isLocal)
