package eu.kanade.tachiyomi.data.track

import eu.kanade.tachiyomi.core.track.suggest.TrackSuggestion
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestion
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestionTarget
import eu.kanade.tachiyomi.feature.manga.state.WorkRelation
import org.junit.Assert.assertEquals
import org.junit.Test

class TrackerEntrySuggestionsTest {
    @Test
    fun `a tracker's entry keeps its tracker id, and a blank cover is none`() {
        val suggestion =
            TrackerEntrySuggestions.toEntrySuggestion(
                TrackSuggestion(syncId = 2, title = "Ao Haru Ride", mediaId = 42L, coverUrl = ""),
            )

        assertEquals(
            EntrySuggestion(
                title = "Ao Haru Ride",
                target = EntrySuggestionTarget.Tracker(trackerId = 2, mediaId = 42L),
                thumbnailUrl = null,
            ),
            suggestion,
        )
    }

    @Test
    fun `the merge's relation kinds read as J2K's labels, any other as related`() {
        assertEquals(
            listOf(
                WorkRelation.PREQUEL,
                WorkRelation.SEQUEL,
                WorkRelation.PARENT,
                WorkRelation.SIDE_STORY,
                WorkRelation.SPIN_OFF,
                WorkRelation.ALTERNATIVE,
                WorkRelation.ADAPTATION,
                WorkRelation.OTHER,
            ),
            listOf("prequel", "sequel", "parent", "side_story", "spin_off", "alternative", "adaptation", "character")
                .map(TrackerEntrySuggestions::workRelation),
        )
    }
}
