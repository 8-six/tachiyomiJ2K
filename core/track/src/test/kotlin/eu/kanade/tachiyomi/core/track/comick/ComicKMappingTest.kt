package eu.kanade.tachiyomi.core.track.comick

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackJson
import eu.kanade.tachiyomi.core.track.TrackStatusLabel
import eu.kanade.tachiyomi.core.track.TrackTestClients
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.domain.library.TrackingStatus
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class ComicKMappingTest {
    private val service =
        ComicK(
            credentials = TrackCredentials(FakeTrackStore()),
            client = TrackTestClients.client(),
            userAgent = ComicKTestSupport.USER_AGENT,
        )

    @Test
    fun `a hid is a number that turns back into the same hid`() {
        assertEquals("cjee7NwJ", "cjee7NwJ".asHidToLong().toHid())
        listOf("kLm_k2Ri", "2mh3cADX", "AAAAAAAA", "________").forEach { hid ->
            assertEquals(hid, hid.asHidToLong().toHid())
        }

        assertEquals(0L, "AAAAAAAA".asHidToLong())
        assertEquals((1L shl 48) - 1, "________".asHidToLong())
        assertNotEquals("cjee7NwJ".asHidToLong(), "kLm_k2Ri".asHidToLong())
    }

    @Test
    fun `things that aren't a hid are refused`() {
        assertThrows<IllegalArgumentException> { "short".asHidToLong() }
        assertThrows<IllegalArgumentException> { (-1L).toHid() }
        assertThrows<IllegalArgumentException> { (1L shl 48).toHid() }
    }

    @Test
    fun `statuses go to the API and back`() {
        service.statuses.forEach { status -> assertEquals(status, status.toApiListStatus().fromApiListStatus()) }
        // ComicK numbers them reading, completed, on hold, dropped, plan to read.
        assertEquals(listOf(1, 2, 3, 5, 4), service.statuses.map { it.toApiListStatus() })
        assertEquals(ComicK.DROPPED, 4.fromApiListStatus())
        assertEquals(ComicK.PLAN_TO_READ, 5.fromApiListStatus())
        // A status ComicK adds later doesn't break reading a library.
        assertEquals(ComicK.READING, 99.fromApiListStatus())
        assertThrows<IllegalArgumentException> { 0.toApiListStatus() }
    }

    @Test
    fun `statuses are listed and labelled as J2K's`() {
        assertEquals(
            listOf(ComicK.READING, ComicK.COMPLETED, ComicK.ON_HOLD, ComicK.PLAN_TO_READ, ComicK.DROPPED),
            service.statuses,
        )
        assertEquals(
            listOf(
                TrackStatusLabel.READING,
                TrackStatusLabel.COMPLETED,
                TrackStatusLabel.PAUSED,
                TrackStatusLabel.PLAN_TO_READ,
                TrackStatusLabel.DROPPED,
            ),
            service.statuses.map(service::statusLabel),
        )
        assertEquals(
            listOf(
                TrackingStatus.READING,
                TrackingStatus.COMPLETED,
                TrackingStatus.ON_HOLD,
                TrackingStatus.PLANNED,
                TrackingStatus.DROPPED,
            ),
            service.statuses.map(service::globalStatus),
        )
        assertNull(service.statusLabel(0))
        assertNull(service.globalStatus(0))
        assertEquals(ComicK.COMPLETED, service.completedStatus)
        assertEquals(ComicK.READING, service.readingStatus)
        assertEquals(ComicK.PLAN_TO_READ, service.planningStatus)
        assertEquals(ComicK.ON_HOLD, service.onHoldStatus)
        assertEquals(ComicK.DROPPED, service.droppedStatus)
    }

    @Test
    fun `scores are 1 to 10 with a dash for not rated`() {
        assertEquals(listOf("-", "1", "2", "3", "4", "5", "6", "7", "8", "9", "10"), service.scoreList())
        assertEquals(7f, service.indexToScore(7))
        assertEquals("7", service.displayScore(Track(syncId = TrackerIds.COMICK, score = 7.6f)))
        assertEquals("0", service.displayScore(Track(syncId = TrackerIds.COMICK)))
    }

    @Test
    fun `the tracker is ComicK without novels or reading dates`() {
        assertEquals(TrackerIds.COMICK, service.id)
        assertEquals("ComicK", service.name)
        assertFalse(service.supportsNovels)
        assertFalse(service.supportsReadingDates)
        assertTrue(service.canRemoveFromService)
        assertFalse(service.isLogged)
        assertEquals("app.houri:/comick-auth", service.redirectUri)
    }

    @Test
    fun `the user agent is J2K's`() {
        assertEquals(
            "Tachiyomi J2K/2.0.0 (eu.kanade.tachiyomi abc1234) (Android) (https://github.com/8-six/tachiyomiJ2K)",
            ComicK.userAgent(versionName = "2.0.0", applicationId = "eu.kanade.tachiyomi", commitSha = "abc1234"),
        )
    }

    @Test
    fun `a library entry becomes a track`() {
        val entry: ComickLibraryEntry = TrackJson.decodeFromString(ComicKTestSupport.fixture("library_entry.json"))

        assertEquals(
            Track(
                syncId = TrackerIds.COMICK,
                mediaId = ComicKTestSupport.mediaId,
                title = "The Extra's Academy Survival Guide",
                status = ComicK.ON_HOLD,
                lastChapterRead = 41.5f,
                score = 7f,
            ),
            entry.toTrack(TrackerIds.COMICK),
        )
    }

    @Test
    fun `a library entry without progress or rating`() {
        val entry: ComickLibraryEntry =
            TrackJson.decodeFromString("""{"data":{"hid":"cjee7NwJ","title":"T","status":1}}""")
        val track = entry.toTrack(TrackerIds.COMICK)

        assertEquals(0f, track.lastChapterRead)
        assertEquals(0f, track.score)
        assertEquals(ComicK.READING, track.status)
    }

    @Test
    fun `a token expires a minute early`() {
        val now = 1_000_000_000_000L
        val fresh = ComickOAuth(accessToken = "a", expiresIn = 900, receivedAt = now)

        assertFalse(fresh.isExpired(now))
        assertFalse(fresh.isExpired(now + 839_000))
        assertTrue(fresh.isExpired(now + 841_000))
        // An absolute time wins over how long it lasts.
        assertTrue(
            ComickOAuth(accessToken = "a", expiresIn = 900, expiresAt = now / 1000 + 10, receivedAt = now)
                .isExpired(now),
        )
        // Without either it's 15 minutes.
        assertFalse(ComickOAuth(accessToken = "a", receivedAt = now).isExpired(now + 800_000))
    }

    @Test
    fun `a token keeps when it was received after being saved`() {
        val token = ComickOAuth(accessToken = "a", refreshToken = "r", expiresIn = 900, receivedAt = 1234L)
        val restored: ComickOAuth = TrackJson.decodeFromString(TrackJson.encodeToString(token))

        assertEquals(1234L, restored.receivedAt)
        assertEquals("r", restored.refreshToken)
    }
}
