package eu.kanade.tachiyomi.core.track.anilist

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackPreferenceKeys
import eu.kanade.tachiyomi.core.track.TrackStatusLabel
import eu.kanade.tachiyomi.core.track.TrackTestClients
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.domain.library.TrackingStatus
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.ZoneOffset

class AnilistScoreTest {
    private val store = FakeTrackStore()
    private val anilist = Anilist(credentials = TrackCredentials(store), client = TrackTestClients.client())

    @Test
    fun `statuses keep J2K's ids, order and labels`() {
        assertEquals(listOf(1, 5, 2, 6, 3, 4), anilist.statuses)
        assertEquals(
            listOf(
                TrackStatusLabel.READING,
                TrackStatusLabel.PLAN_TO_READ,
                TrackStatusLabel.COMPLETED,
                TrackStatusLabel.REREADING,
                TrackStatusLabel.PAUSED,
                TrackStatusLabel.DROPPED,
            ),
            anilist.statuses.map(anilist::statusLabel),
        )
        assertEquals(
            listOf(
                TrackingStatus.READING,
                TrackingStatus.PLANNED,
                TrackingStatus.COMPLETED,
                TrackingStatus.REREADING,
                TrackingStatus.ON_HOLD,
                TrackingStatus.DROPPED,
            ),
            anilist.statuses.map(anilist::globalStatus),
        )
        assertNull(anilist.statusLabel(0))
        assertNull(anilist.globalStatus(0))
        assertEquals(TrackerIds.ANILIST, anilist.id)
        assertEquals(Anilist.PAUSED, anilist.onHoldStatus)
        assertEquals(Anilist.DROPPED, anilist.droppedStatus)
        assertEquals(Anilist.REREADING, anilist.rereadingStatus)
    }

    @Test
    fun `list statuses map both ways`() {
        val listStatuses = listOf("CURRENT", "PLANNING", "COMPLETED", "REPEATING", "PAUSED", "DROPPED")

        assertEquals(listStatuses, anilist.statuses.map(::toAnilistStatus))
        assertEquals(anilist.statuses, listStatuses.map(::toTrackStatus))
        assertEquals("CURRENT", toAnilistStatus(0))
        assertEquals(Anilist.READING, toTrackStatus("UNKNOWN"))
    }

    @Test
    fun `the default score format is ten points`() {
        assertEquals(Anilist.POINT_10, anilist.scoreType)
        assertEquals((0..10).map(Int::toString), anilist.scoreList())
        assertEquals(70f, anilist.indexToScore(7))
        assertEquals("7", anilist.displayScore(track(score = 75f)))
        assertEquals(7.5f, anilist.get10PointScore(75f))
    }

    @Test
    fun `a hundred points`() {
        scoreType(Anilist.POINT_100)

        assertEquals(101, anilist.scoreList().size)
        assertEquals(42f, anilist.indexToScore(42))
        assertEquals("42", anilist.displayScore(track(score = 42f)))
    }

    @Test
    fun `ten points with decimals`() {
        scoreType(Anilist.POINT_10_DECIMAL)

        assertEquals("7.5", anilist.scoreList()[75])
        assertEquals(75f, anilist.indexToScore(75))
        assertEquals("7.5", anilist.displayScore(track(score = 75f)))
    }

    @Test
    fun `five stars`() {
        scoreType(Anilist.POINT_5)

        assertEquals(listOf("0 ★", "1 ★", "2 ★", "3 ★", "4 ★", "5 ★"), anilist.scoreList())
        assertEquals(listOf(0f, 10f, 30f, 50f, 70f, 90f), (0..5).map(anilist::indexToScore))
        assertEquals(
            listOf("0 ★", "1 ★", "2 ★", "3 ★", "4 ★", "5 ★"),
            listOf(0f, 10f, 30f, 50f, 70f, 90f).map { anilist.displayScore(track(score = it)) },
        )
    }

    @Test
    fun `three smileys`() {
        scoreType(Anilist.POINT_3)

        assertEquals(listOf("-", "😦", "😐", "😊"), anilist.scoreList())
        assertEquals(listOf(0f, 35f, 60f, 85f), (0..3).map(anilist::indexToScore))
        assertEquals(
            listOf("0", "😦", "😐", "😊"),
            listOf(0f, 35f, 60f, 85f).map { anilist.displayScore(track(score = it)) },
        )
    }

    @Test
    fun `an unknown score format fails as in J2K`() {
        scoreType("POINT_7")

        assertThrows<IllegalStateException> { anilist.scoreList() }
        assertThrows<IllegalStateException> { anilist.indexToScore(1) }
        assertThrows<IllegalStateException> { anilist.displayScore(track(score = 1f)) }
    }

    @Test
    fun `reading dates map to AniList dates in the zone`() {
        val zone = ZoneOffset.UTC
        val millis = AnilistTestSupport.epochMillis(year = 2024, month = 2, day = 29)

        assertNull(anilistDate(millis = 0, zone = zone))
        assertNull(anilistDate(millis = -1, zone = zone)?.year)
        assertEquals(29, anilistDate(millis = millis + 1_000, zone = zone)?.day)
        assertEquals(millis, AnilistDto.FuzzyDate(year = 2024, month = 2, day = 29).toEpochMillis(zone))
        assertEquals(0L, AnilistDto.FuzzyDate(year = 2024, month = 2, day = 30).toEpochMillis(zone))
        assertEquals(0L, AnilistDto.FuzzyDate(year = 2024).toEpochMillis(zone))
    }

    private fun scoreType(type: String) {
        store.putString(key = TrackPreferenceKeys.ANILIST_SCORE_TYPE, value = type)
    }

    private fun track(score: Float): Track = Track(syncId = TrackerIds.ANILIST, score = score)
}
