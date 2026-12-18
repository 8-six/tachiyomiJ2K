package eu.kanade.tachiyomi.core.track.suggest

import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackRelation
import eu.kanade.tachiyomi.core.track.TrackSearch
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class TrackSuggestionMergeTest {
    private fun search(
        title: String,
        syncId: Int = 2,
        mediaId: Long = 0,
    ) = TrackSearch(
        track = Track(syncId = syncId, mediaId = mediaId, title = title, trackingUrl = "https://t/$mediaId"),
        coverUrl = "https://c/$mediaId",
    )

    private fun suggestion(
        title: String,
        syncId: Int,
    ) = TrackSuggestion(syncId = syncId, title = title)

    private fun relation(
        kind: String,
        title: String,
        syncId: Int = 2,
    ) = TrackRelation(syncId = syncId, kind = kind, title = title)

    @Test
    fun `a tracker's recommendations leave out the work itself and repeats, ignoring case and punctuation`() {
        val found =
            TrackSuggestionMerge.recommendations(
                workTitles = listOf("Solo Leveling", "Na Honjaman Level Up"),
                found =
                    listOf(
                        search("SOLO-LEVELING", mediaId = 1),
                        search("Tower of God", mediaId = 2),
                        search("tower of god!", mediaId = 3),
                        search("na honjaman level up", mediaId = 4),
                        search("The Beginning After the End", mediaId = 5),
                    ),
            )

        assertEquals(listOf("Tower of God", "The Beginning After the End"), found.map { it.title })
        assertEquals(
            TrackSuggestion(
                syncId = 2,
                title = "Tower of God",
                mediaId = 2,
                coverUrl = "https://c/2",
                trackingUrl = "https://t/2",
            ),
            found.first(),
        )
    }

    @Test
    fun `recommendations stop at a row's worth`() {
        val found =
            TrackSuggestionMerge.recommendations(
                workTitles = emptyList(),
                found = (1..40).map { search("Work $it", mediaId = it.toLong()) },
            )

        assertEquals(TrackSuggestionMerge.MAX_SUGGESTIONS, found.size)
    }

    @Test
    fun `interleaving takes from each tracker in turn and keeps the first of a repeated title`() {
        val merged =
            TrackSuggestionMerge.interleave(
                listOf(
                    listOf(suggestion("A", 1), suggestion("B", 1), suggestion("C", 1)),
                    listOf(suggestion("b", 2), suggestion("D", 2)),
                    emptyList(),
                    listOf(suggestion("E", 3)),
                ),
            )

        assertEquals(
            listOf("A" to 1, "b" to 2, "E" to 3, "D" to 2, "C" to 1),
            merged.map { it.title to it.syncId },
        )
    }

    @Test
    fun `relations come prequels first in J2K's order, unknown kinds last, without the work or repeats`() {
        val merged =
            TrackSuggestionMerge.relations(
                workTitles = listOf("Main"),
                found =
                    listOf(
                        listOf(
                            relation(kind = "SIDE_STORY", title = "Gaiden", syncId = 2),
                            relation(kind = "CHARACTER", title = "Crossover", syncId = 2),
                            relation(kind = "SEQUEL", title = "Part 2", syncId = 2),
                        ),
                        listOf(
                            relation(kind = "sequel", title = "part 2", syncId = 11),
                            relation(kind = "series", title = "Origin", syncId = 11),
                            relation(kind = "prequel", title = "Part 0", syncId = 11),
                            relation(kind = "sequel", title = "MAIN", syncId = 11),
                        ),
                    ),
            )

        assertEquals(
            listOf(
                "prequel" to "Part 0",
                "sequel" to "Part 2",
                "parent" to "Origin",
                "side_story" to "Gaiden",
                "character" to "Crossover",
            ),
            merged.map { it.relation to it.title },
        )
        assertEquals(2, merged[1].syncId)
    }

    @Test
    fun `relation kinds share one name across trackers`() {
        assertEquals("side_story", TrackSuggestionMerge.relationKind("SIDE_STORY"))
        assertEquals("spin_off", TrackSuggestionMerge.relationKind("spin-off"))
        assertEquals("parent", TrackSuggestionMerge.relationKind("series"))
    }
}
