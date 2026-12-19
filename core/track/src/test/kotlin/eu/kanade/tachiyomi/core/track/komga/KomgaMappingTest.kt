package eu.kanade.tachiyomi.core.track.komga

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.NewTrackInfo
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackPreferenceKeys
import eu.kanade.tachiyomi.core.track.TrackStatusLabel
import eu.kanade.tachiyomi.core.track.TrackTestClients
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.withNewTrackInfo
import eu.kanade.tachiyomi.domain.library.TrackingStatus
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class KomgaMappingTest {
    private val store = FakeTrackStore()

    private val service = Komga(credentials = TrackCredentials(store), client = TrackTestClients.client())

    @Test
    fun `the statuses are J2K's in its order`() {
        assertEquals(TrackerIds.KOMGA, service.id)
        assertEquals("Komga", service.name)
        assertEquals(listOf(Komga.UNREAD, Komga.READING, Komga.COMPLETED), service.statuses)
        assertEquals(Komga.COMPLETED, service.completedStatus)
        assertEquals(Komga.READING, service.readingStatus)
        assertEquals(Komga.UNREAD, service.planningStatus)
        assertFalse(service.supportsNovels)
        assertFalse(service.supportsReadingDates)
        assertFalse(service.supportsPrivateTracking)
        assertFalse(service.canRemoveFromService)
    }

    @Test
    fun `status labels follow J2K's strings`() {
        assertEquals(TrackStatusLabel.UNREAD, service.statusLabel(Komga.UNREAD))
        assertEquals(TrackStatusLabel.CURRENTLY_READING, service.statusLabel(Komga.READING))
        assertEquals(TrackStatusLabel.COMPLETED, service.statusLabel(Komga.COMPLETED))
        assertNull(service.statusLabel(UNKNOWN_STATUS))
    }

    @Test
    fun `global statuses follow J2K's`() {
        assertEquals(TrackingStatus.PLANNED, service.globalStatus(Komga.UNREAD))
        assertEquals(TrackingStatus.READING, service.globalStatus(Komga.READING))
        assertEquals(TrackingStatus.COMPLETED, service.globalStatus(Komga.COMPLETED))
        assertNull(service.globalStatus(UNKNOWN_STATUS))
    }

    @Test
    fun `there are no scores`() {
        assertTrue(service.scoreList().isEmpty())
        assertEquals("", service.displayScore(Track(syncId = TrackerIds.KOMGA, score = SOME_SCORE)))
    }

    @Test
    fun `login saves the dummy credentials whatever is typed and logout forgets them`() =
        runTest {
            assertFalse(service.isLogged)

            service.login(username = "reader", password = "fake-password")

            assertEquals("user", store.values[TrackPreferenceKeys.username(TrackerIds.KOMGA)])
            assertEquals("pass", store.values[TrackPreferenceKeys.password(TrackerIds.KOMGA)])
            assertFalse("fake-password" in store.values.values)
            assertTrue(service.isLogged)

            service.logout()

            assertFalse(service.isLogged)
            assertTrue(store.values.isEmpty())
        }

    @Test
    fun `loginNoop turns the tracker on`() {
        service.loginNoop()

        assertTrue(service.isLogged)
        assertEquals("user", service.username)
    }

    @Test
    fun `only the Komga source is accepted`() {
        assertEquals(listOf("eu.kanade.tachiyomi.extension.all.komga.Komga"), service.acceptedSources)
        assertTrue(service.accepts("eu.kanade.tachiyomi.extension.all.komga.Komga"))
        assertFalse(service.accepts("eu.kanade.tachiyomi.extension.all.kavita.Kavita"))
        assertFalse(service.accepts(null))
    }

    @Test
    fun `a track is from Komga when its url is the work's and the source is Komga`() {
        val track = Track(syncId = TrackerIds.KOMGA, trackingUrl = WORK_URL)

        assertTrue(service.isTrackFrom(track = track, workUrl = WORK_URL, sourceClassName = Komga.KOMGA_SOURCE))
        assertFalse(service.isTrackFrom(track = track, workUrl = OTHER_URL, sourceClassName = Komga.KOMGA_SOURCE))
        assertFalse(service.isTrackFrom(track = track, workUrl = WORK_URL, sourceClassName = null))
    }

    @Test
    fun `a track migrates to another Komga work only`() {
        val track = Track(syncId = TrackerIds.KOMGA, trackingUrl = WORK_URL)

        assertEquals(
            OTHER_URL,
            service
                .migrateTrack(track = track, workUrl = OTHER_URL, newSourceClassName = Komga.KOMGA_SOURCE)
                ?.trackingUrl,
        )
        assertNull(service.migrateTrack(track = track, workUrl = OTHER_URL, newSourceClassName = "other.Source"))
    }

    @Test
    fun `a new track starts as the library says`() {
        val info = NewTrackInfo(isAllRead = false, lastChapterRead = 0f, firstReadAt = 0L, lastReadAt = 0L)

        val started = service.withNewTrackInfo(track = Track(syncId = TrackerIds.KOMGA), info = info)

        assertEquals(Komga.UNREAD, started.status)
    }

    @Test
    fun `reading moves an unread track to reading`() {
        val unread = Track(syncId = TrackerIds.KOMGA, status = Komga.UNREAD, lastChapterRead = 2f, totalChapters = 2)

        val read = service.updateTrackStatus(track = unread, setToReadStatus = true)

        assertEquals(Komga.READING, read.status)
    }

    private companion object {
        const val UNKNOWN_STATUS = 99
        const val SOME_SCORE = 7f
        const val WORK_URL = "http://192.168.1.20:25600/api/v1/series/0C6N0DXTZQ1KD"
        const val OTHER_URL = "http://192.168.1.20:25600/api/v1/series/0C6N0E4K9R2PF"
    }
}
