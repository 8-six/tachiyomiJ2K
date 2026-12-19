package eu.kanade.tachiyomi.core.track.myanimelist

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackStatusLabel
import eu.kanade.tachiyomi.core.track.TrackTestClients
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.domain.library.TrackingStatus
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class MyAnimeListStatusTest {
    private val service =
        MyAnimeList(credentials = TrackCredentials(FakeTrackStore()), client = TrackTestClients.client())

    @Test
    fun `statuses keep J2K's ids and order`() {
        assertEquals(listOf(1, 2, 3, 4, 6), service.statuses)
        assertEquals(MyAnimeList.READING, service.readingStatus)
        assertEquals(MyAnimeList.COMPLETED, service.completedStatus)
        assertEquals(MyAnimeList.PLAN_TO_READ, service.planningStatus)
        assertEquals(MyAnimeList.ON_HOLD, service.onHoldStatus)
        assertEquals(MyAnimeList.DROPPED, service.droppedStatus)
        assertEquals(TrackerIds.MYANIMELIST, service.id)
    }

    @Test
    fun `every status has its label and library status`() {
        val expected =
            mapOf(
                MyAnimeList.READING to (TrackStatusLabel.READING to TrackingStatus.READING),
                MyAnimeList.COMPLETED to (TrackStatusLabel.COMPLETED to TrackingStatus.COMPLETED),
                MyAnimeList.ON_HOLD to (TrackStatusLabel.ON_HOLD to TrackingStatus.ON_HOLD),
                MyAnimeList.DROPPED to (TrackStatusLabel.DROPPED to TrackingStatus.DROPPED),
                MyAnimeList.PLAN_TO_READ to (TrackStatusLabel.PLAN_TO_READ to TrackingStatus.PLANNED),
                MyAnimeList.REREADING to (TrackStatusLabel.REREADING to TrackingStatus.REREADING),
            )

        expected.forEach { (status, labels) ->
            assertEquals(labels.first, service.statusLabel(status))
            assertEquals(labels.second, service.globalStatus(status))
        }

        assertNull(service.statusLabel(5))
        assertNull(service.globalStatus(5))
    }

    @Test
    fun `statuses map to MyAnimeList's names and back`() {
        val names =
            mapOf(
                MyAnimeList.READING to "reading",
                MyAnimeList.COMPLETED to "completed",
                MyAnimeList.ON_HOLD to "on_hold",
                MyAnimeList.DROPPED to "dropped",
                MyAnimeList.PLAN_TO_READ to "plan_to_read",
            )

        names.forEach { (status, name) ->
            assertEquals(name, Track(syncId = TrackerIds.MYANIMELIST, status = status).toMyAnimeListStatus())
            assertEquals(status, statusFromMyAnimeList(name))
        }

        assertEquals(
            "reading",
            Track(syncId = TrackerIds.MYANIMELIST, status = MyAnimeList.REREADING).toMyAnimeListStatus(),
        )
        assertNull(Track(syncId = TrackerIds.MYANIMELIST, status = 0).toMyAnimeListStatus())
        assertEquals(MyAnimeList.READING, statusFromMyAnimeList("unknown"))
    }

    @Test
    fun `scores are whole points from 0 to 10`() {
        assertEquals((0..10).map(Int::toString), service.scoreList())
        assertEquals(7f, service.indexToScore(7))
        assertEquals("7", service.displayScore(Track(syncId = TrackerIds.MYANIMELIST, score = 7.6f)))
        assertEquals("0", service.displayScore(Track(syncId = TrackerIds.MYANIMELIST)))
    }

    @Test
    fun `MyAnimeList tracks novels with reading dates and removal`() {
        assertEquals("MyAnimeList", service.name)
        assertEquals(true, service.supportsNovels)
        assertEquals(true, service.supportsReadingDates)
        assertEquals(true, service.canRemoveFromService)
        assertEquals(true, MyAnimeListApi.isWantedType(mediaType = "light novel", novel = true))
        assertEquals(true, MyAnimeListApi.isWantedType(mediaType = "novel", novel = true))
        assertEquals(false, MyAnimeListApi.isWantedType(mediaType = "manhwa", novel = true))
        assertEquals(true, MyAnimeListApi.isWantedType(mediaType = "one shot", novel = false))
    }
}
