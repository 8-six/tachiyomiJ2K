package eu.kanade.tachiyomi.core.track.kavita

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.NewTrackInfo
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackPreferenceKeys
import eu.kanade.tachiyomi.core.track.TrackStatusLabel
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.kavita.KavitaTestSupport.FAKE_API_KEY
import eu.kanade.tachiyomi.core.track.kavita.KavitaTestSupport.FAKE_TOKEN
import eu.kanade.tachiyomi.core.track.kavita.KavitaTestSupport.FakeSourceSettings
import eu.kanade.tachiyomi.core.track.kavita.KavitaTestSupport.service
import eu.kanade.tachiyomi.core.track.withNewTrackInfo
import eu.kanade.tachiyomi.domain.library.TrackingStatus
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class KavitaMappingTest {
    private val kavita = service(FakeSourceSettings())

    @Test
    fun `statuses keep J2K's ids, labels and library statuses`() {
        assertEquals(listOf(1, 2, 3), kavita.statuses)
        assertEquals(Kavita.COMPLETED, kavita.completedStatus)
        assertEquals(Kavita.READING, kavita.readingStatus)
        assertEquals(Kavita.UNREAD, kavita.planningStatus)
        assertEquals(TrackStatusLabel.UNREAD, kavita.statusLabel(Kavita.UNREAD))
        assertEquals(TrackStatusLabel.READING, kavita.statusLabel(Kavita.READING))
        assertEquals(TrackStatusLabel.COMPLETED, kavita.statusLabel(Kavita.COMPLETED))
        assertNull(kavita.statusLabel(status = 4))
        assertEquals(TrackingStatus.PLANNED, kavita.globalStatus(Kavita.UNREAD))
        assertEquals(TrackingStatus.READING, kavita.globalStatus(Kavita.READING))
        assertEquals(TrackingStatus.COMPLETED, kavita.globalStatus(Kavita.COMPLETED))
        assertNull(kavita.globalStatus(status = 0))
    }

    @Test
    fun `Kavita has no scores, reading dates or novels`() {
        assertTrue(kavita.scoreList().isEmpty())
        assertEquals("", kavita.displayScore(Track(syncId = TrackerIds.KAVITA, score = 7f)))
        assertFalse(kavita.supportsReadingDates)
        assertFalse(kavita.supportsNovels)
        assertFalse(kavita.canRemoveFromService)
        assertEquals("Kavita", kavita.name)
        assertEquals(TrackerIds.KAVITA, kavita.id)
    }

    @Test
    fun `source ids are the extension's, from the MD5 of the instance key`() {
        assertEquals(7_266_875_667_263_635_239L, Kavita.sourceId(1))
        assertEquals(3_764_816_291_200_082_561L, Kavita.sourceId(2))
        assertEquals(778_637_366_235_559_582L, Kavita.sourceId(3))
    }

    @Test
    fun `the user agent is J2K's`() {
        assertEquals("Tachiyomi Kavita v1.2.3", Kavita.userAgent("1.2.3"))
    }

    @Test
    fun `logging in saves dummy credentials and logging out clears them`() =
        runTest {
            val store = FakeTrackStore()
            val service = service(settings = FakeSourceSettings(), store = store)

            assertFalse(service.isLogged)
            service.login(username = "anything", password = "ignored")

            assertTrue(service.isLogged)
            assertEquals("user", store.values[TrackPreferenceKeys.username(TrackerIds.KAVITA)])
            assertEquals("pass", store.values[TrackPreferenceKeys.password(TrackerIds.KAVITA)])
            service.logout()

            assertFalse(service.isLogged)
            service.loginNoop()

            assertTrue(service.isLogged)
        }

    @Test
    fun `only the Kavita source is accepted`() {
        val track = Track(syncId = TrackerIds.KAVITA, trackingUrl = "$API/Series/12")

        assertEquals(listOf("eu.kanade.tachiyomi.extension.all.kavita.Kavita"), kavita.acceptedSources)
        assertTrue(
            kavita.isTrackFrom(track = track, workUrl = track.trackingUrl, sourceClassName = Kavita.SOURCE_CLASS_NAME),
        )
        assertFalse(kavita.isTrackFrom(track = track, workUrl = track.trackingUrl, sourceClassName = KOMGA_SOURCE))
        assertFalse(
            kavita.isTrackFrom(track = track, workUrl = "$API/Series/13", sourceClassName = Kavita.SOURCE_CLASS_NAME),
        )
        assertEquals(
            track.copy(trackingUrl = MOVED_URL),
            kavita.migrateTrack(track = track, workUrl = MOVED_URL, newSourceClassName = Kavita.SOURCE_CLASS_NAME),
        )
        assertNull(kavita.migrateTrack(track = track, workUrl = MOVED_URL, newSourceClassName = KOMGA_SOURCE))
    }

    @Test
    fun `a new track starts where the reader is`() {
        val track = Track(syncId = TrackerIds.KAVITA)
        val info = NewTrackInfo(isAllRead = false, lastChapterRead = 0f, firstReadAt = 0L, lastReadAt = 0L)

        assertEquals(Kavita.UNREAD, kavita.withNewTrackInfo(track, info).status)
        assertEquals(
            Kavita.COMPLETED,
            kavita.withNewTrackInfo(track, info.copy(isAllRead = true, lastChapterRead = 40f)).status,
        )
    }

    @Test
    fun `tokens and keys never show in toString or exception messages`() {
        val auth = SourceAuth(sourceId = 1, apiUrl = "https://kavita.example.invalid/api", jwtToken = FAKE_TOKEN)
        val dto = AuthenticationDto(username = "reader", token = FAKE_TOKEN, apiKey = FAKE_API_KEY)
        val texts =
            listOf(
                auth.toString(),
                dto.toString(),
                OAuth(listOf(auth)).toString(),
                TrackerException.Unauthorized(TrackerIds.KAVITA).message.orEmpty(),
                TrackerException.InvalidResponse(TrackerIds.KAVITA).message.orEmpty(),
            )

        for (text in texts) {
            assertFalse(FAKE_TOKEN in text, text)
            assertFalse(FAKE_API_KEY in text, text)
        }

        assertTrue("https://kavita.example.invalid/api" in auth.toString())
    }

    private companion object {
        const val API = "https://kavita.example.invalid/api"
        const val MOVED_URL = "https://other.example.invalid/api/Series/40"
        const val KOMGA_SOURCE = "eu.kanade.tachiyomi.extension.all.komga.Komga"
    }
}
