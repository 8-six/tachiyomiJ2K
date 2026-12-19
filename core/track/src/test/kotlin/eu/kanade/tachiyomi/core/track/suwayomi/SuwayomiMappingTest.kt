package eu.kanade.tachiyomi.core.track.suwayomi

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackStatusLabel
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.suwayomi.SuwayomiTestSupport.FakeSourceSettings
import eu.kanade.tachiyomi.core.track.suwayomi.SuwayomiTestSupport.TACHIDESK_SOURCE_ID
import eu.kanade.tachiyomi.core.track.suwayomi.SuwayomiTestSupport.service
import eu.kanade.tachiyomi.domain.library.TrackingStatus
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SuwayomiMappingTest {
    private val service = service(FakeSourceSettings())

    private val track =
        Track(
            syncId = TrackerIds.SUWAYOMI,
            workId = 10L,
            trackingUrl = "http://192.168.1.20:4567/api/v1/manga/42",
        )

    @Test
    fun `the Tachidesk source id is J2K's MD5 of its key`() {
        assertEquals(TACHIDESK_SOURCE_ID, TachideskApi.TACHIDESK_SOURCE_ID)
    }

    @Test
    fun `statuses keep J2K's ids, order and labels`() {
        assertEquals(TrackerIds.SUWAYOMI, service.id)
        assertEquals("Suwayomi", service.name)
        assertEquals(listOf(1, 2, 3), service.statuses)
        assertEquals(Suwayomi.COMPLETED, service.completedStatus)
        assertEquals(Suwayomi.READING, service.readingStatus)
        assertEquals(Suwayomi.UNREAD, service.planningStatus)
        assertEquals(
            listOf(TrackStatusLabel.UNREAD, TrackStatusLabel.READING, TrackStatusLabel.COMPLETED),
            service.statuses.map(service::statusLabel),
        )
        assertEquals(
            listOf(TrackingStatus.PLANNED, TrackingStatus.READING, TrackingStatus.COMPLETED),
            service.statuses.map(service::globalStatus),
        )
        assertNull(service.statusLabel(0))
        assertNull(service.globalStatus(4))
    }

    @Test
    fun `there are no scores`() {
        assertTrue(service.scoreList().isEmpty())
        assertEquals("", service.displayScore(track.copy(score = 8f)))
        assertFalse(service.supportsNovels)
        assertFalse(service.canRemoveFromService)
        assertFalse(service.supportsReadingDates)
    }

    @Test
    fun `reading a planned entry moves it to reading`() {
        val planned = track.copy(status = Suwayomi.UNREAD, lastChapterRead = 2f)

        assertEquals(
            Suwayomi.READING,
            service.updateTrackStatus(track = planned, setToReadStatus = true).status,
        )
    }

    @Test
    fun `login saves J2K's dummy credentials and logout forgets them`() =
        runTest {
            val store = FakeTrackStore()
            val service = service(settings = FakeSourceSettings(), store = store)

            assertFalse(service.isLogged)

            service.login(username = "anyone", password = "anything")

            assertTrue(service.isLogged)
            assertEquals("user", service.username)
            assertFalse(store.values.containsValue("anything"))

            service.logout()

            assertFalse(service.isLogged)

            service.loginNoop()

            assertTrue(service.isLogged)
        }

    @Test
    fun `only the Tachidesk source is accepted`() {
        val tachidesk = "eu.kanade.tachiyomi.extension.all.tachidesk.Tachidesk"

        assertEquals(listOf(tachidesk), service.acceptedSources)
        assertTrue(service.accepts(tachidesk))
        assertFalse(service.accepts("eu.kanade.tachiyomi.extension.all.komga.Komga"))
        assertFalse(service.accepts(null))
        assertTrue(service.isTrackFrom(track = track, workUrl = track.trackingUrl, sourceClassName = tachidesk))
        assertEquals(
            track.copy(trackingUrl = "43"),
            service.migrateTrack(track = track, workUrl = "43", newSourceClassName = tachidesk),
        )
        assertNull(service.migrateTrack(track = track, workUrl = "43", newSourceClassName = "other.Source"))
    }
}
