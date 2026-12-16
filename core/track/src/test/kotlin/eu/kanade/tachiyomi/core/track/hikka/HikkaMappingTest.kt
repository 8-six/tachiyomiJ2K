package eu.kanade.tachiyomi.core.track.hikka

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackStatusLabel
import eu.kanade.tachiyomi.core.track.TrackTestClients
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.hikka.HikkaTestSupport.oauthClient
import eu.kanade.tachiyomi.domain.library.TrackingStatus
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class HikkaMappingTest {
    private val hikka =
        Hikka(
            credentials = TrackCredentials(FakeTrackStore()),
            client = TrackTestClients.client(),
            oauthClient = oauthClient,
        )

    @Test
    fun `the service keeps J2K's id, statuses and capabilities`() {
        assertEquals(TrackerIds.HIKKA, hikka.id)
        assertEquals("Hikka", hikka.name)
        assertEquals(listOf(4, 1, 2, 0, 3, 5), hikka.statuses)
        assertEquals(Hikka.COMPLETED, hikka.completedStatus)
        assertEquals(Hikka.READING, hikka.readingStatus)
        assertEquals(Hikka.PLAN_TO_READ, hikka.planningStatus)
        assertEquals(Hikka.ON_HOLD, hikka.onHoldStatus)
        assertEquals(Hikka.DROPPED, hikka.droppedStatus)
        assertEquals(Hikka.REREADING, hikka.rereadingStatus)
        assertTrue(hikka.supportsReadingDates)
        assertTrue(hikka.canRemoveFromService)
        assertFalse(hikka.supportsNovels)
        assertFalse(hikka.supportsPrivateTracking)
        assertEquals("tachiyomij2k://hikka-auth", hikka.redirectUri)
    }

    @Test
    fun `status labels and library statuses follow J2K's names`() {
        val expected =
            mapOf(
                Hikka.READING to (TrackStatusLabel.READING to TrackingStatus.READING),
                Hikka.PLAN_TO_READ to (TrackStatusLabel.PLAN_TO_READ to TrackingStatus.PLANNED),
                Hikka.COMPLETED to (TrackStatusLabel.COMPLETED to TrackingStatus.COMPLETED),
                Hikka.ON_HOLD to (TrackStatusLabel.ON_HOLD to TrackingStatus.ON_HOLD),
                Hikka.DROPPED to (TrackStatusLabel.DROPPED to TrackingStatus.DROPPED),
                Hikka.REREADING to (TrackStatusLabel.REREADING to TrackingStatus.REREADING),
            )

        expected.forEach { (status, labels) ->
            assertEquals(labels.first, hikka.statusLabel(status))
            assertEquals(labels.second, hikka.globalStatus(status))
        }

        assertNull(hikka.statusLabel(-1))
        assertNull(hikka.globalStatus(-1))
    }

    @Test
    fun `scores run from 0 to 10 and show as whole numbers`() {
        assertEquals((0..10).map(Int::toString), hikka.scoreList())
        assertEquals(7f, hikka.indexToScore(7))
        assertEquals("8", hikka.displayScore(Track(syncId = TrackerIds.HIKKA, score = 8.9f)))
        assertEquals("0", hikka.displayScore(Track(syncId = TrackerIds.HIKKA)))
    }

    @Test
    fun `statuses map to Hikka's names and back`() {
        val names =
            mapOf(
                Hikka.READING to "reading",
                Hikka.COMPLETED to "completed",
                Hikka.ON_HOLD to "on_hold",
                Hikka.DROPPED to "dropped",
                Hikka.PLAN_TO_READ to "planned",
            )

        names.forEach { (status, name) ->
            assertEquals(name, Track(syncId = TrackerIds.HIKKA, status = status).toApiStatus())
            assertEquals(status, toTrackStatus(name))
        }

        assertEquals("reading", Track(syncId = TrackerIds.HIKKA, status = Hikka.REREADING).toApiStatus())
        assertThrows<IllegalArgumentException> { Track(syncId = TrackerIds.HIKKA, status = 9).toApiStatus() }
        assertThrows<TrackerException.InvalidResponse> { toTrackStatus("rereading") }
    }

    @Test
    fun `the media id of a slug is stable and positive`() {
        val id = stringToNumber("berserk-fb9fbd")

        assertEquals(id, stringToNumber("berserk-fb9fbd"))
        assertTrue(id >= 0L)
        assertNotEquals(id, stringToNumber("vagabond-1d2b3c"))
    }

    @Test
    fun `the slug is the fifth part of the tracking URL`() {
        val track = Track(syncId = TrackerIds.HIKKA, trackingUrl = "https://hikka.io/manga/berserk-fb9fbd")

        assertEquals("berserk-fb9fbd", track.slug())
        assertThrows<TrackerException.NotFound> { track.copy(trackingUrl = "https://hikka.io/manga").slug() }
    }

    @Test
    fun `dates convert between Hikka's seconds and the track's milliseconds`() {
        assertEquals(1_705_320_000_000L, secondsToMillis(1_705_320_000L))
        assertEquals(0L, secondsToMillis(null))
        assertEquals(1_705_320_000L, millisToSeconds(1_705_320_000_999L))
        assertNull(millisToSeconds(0L))
    }
}
