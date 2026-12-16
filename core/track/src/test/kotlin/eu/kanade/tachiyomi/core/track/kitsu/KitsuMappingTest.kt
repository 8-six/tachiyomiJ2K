package eu.kanade.tachiyomi.core.track.kitsu

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackStatusLabel
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.oauth.OAuthClient
import eu.kanade.tachiyomi.domain.library.TrackingStatus
import okhttp3.OkHttpClient
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.ZoneOffset
import java.util.Locale

class KitsuMappingTest {
    private val kitsu =
        Kitsu(
            credentials = TrackCredentials(FakeTrackStore()),
            client = OkHttpClient(),
            oauthClient = OAuthClient(clientId = "test-client", clientSecret = "test-secret"),
        )

    @Test
    fun `the service keeps J2K's id, statuses and capabilities`() {
        assertEquals(TrackerIds.KITSU, kitsu.id)
        assertEquals("Kitsu", kitsu.name)
        assertEquals(listOf(1, 5, 2, 3, 4), kitsu.statuses)
        assertEquals(Kitsu.COMPLETED, kitsu.completedStatus)
        assertEquals(Kitsu.READING, kitsu.readingStatus)
        assertEquals(Kitsu.PLAN_TO_READ, kitsu.planningStatus)
        assertEquals(Kitsu.ON_HOLD, kitsu.onHoldStatus)
        assertEquals(Kitsu.DROPPED, kitsu.droppedStatus)
        assertTrue(kitsu.supportsNovels)
        assertTrue(kitsu.supportsReadingDates)
        assertTrue(kitsu.supportsPrivateTracking)
        assertTrue(kitsu.canRemoveFromService)
        assertFalse(kitsu.isLogged)
    }

    @Test
    fun `statuses map to J2K's labels and library statuses`() {
        assertEquals(TrackStatusLabel.CURRENTLY_READING, kitsu.statusLabel(Kitsu.READING))
        assertEquals(TrackStatusLabel.WANT_TO_READ, kitsu.statusLabel(Kitsu.PLAN_TO_READ))
        assertEquals(TrackStatusLabel.COMPLETED, kitsu.statusLabel(Kitsu.COMPLETED))
        assertEquals(TrackStatusLabel.ON_HOLD, kitsu.statusLabel(Kitsu.ON_HOLD))
        assertEquals(TrackStatusLabel.DROPPED, kitsu.statusLabel(Kitsu.DROPPED))
        assertNull(kitsu.statusLabel(0))

        assertEquals(TrackingStatus.READING, kitsu.globalStatus(Kitsu.READING))
        assertEquals(TrackingStatus.PLANNED, kitsu.globalStatus(Kitsu.PLAN_TO_READ))
        assertEquals(TrackingStatus.COMPLETED, kitsu.globalStatus(Kitsu.COMPLETED))
        assertEquals(TrackingStatus.ON_HOLD, kitsu.globalStatus(Kitsu.ON_HOLD))
        assertEquals(TrackingStatus.DROPPED, kitsu.globalStatus(Kitsu.DROPPED))
        assertNull(kitsu.globalStatus(0))
    }

    @Test
    fun `statuses go to Kitsu's names and back`() {
        val names = mapOf(1 to "current", 2 to "completed", 3 to "on_hold", 4 to "dropped", 5 to "planned")

        names.forEach { (status, name) ->
            assertEquals(name, Track(syncId = TrackerIds.KITSU, status = status).toKitsuStatus())
            assertEquals(status, kitsuStatus(name))
        }

        assertNull(kitsuStatus("rewatching"))
        assertThrows<IllegalArgumentException> { Track(syncId = TrackerIds.KITSU, status = 0).toKitsuStatus() }
    }

    @Test
    fun `scores are half points out of ten, sent out of twenty`() {
        val scores = withLocale { kitsu.scoreList() }

        assertEquals(20, scores.size)
        assertEquals(listOf("0", "1", "1.5", "2"), scores.take(4))
        assertEquals("10", scores.last())
        assertEquals(0f, kitsu.indexToScore(0))
        assertEquals(1f, kitsu.indexToScore(1))
        assertEquals(1.5f, kitsu.indexToScore(2))
        assertEquals(10f, kitsu.indexToScore(19))
        assertEquals("7.5", withLocale { kitsu.displayScore(Track(syncId = TrackerIds.KITSU, score = 7.5f)) })
        assertEquals("8", withLocale { kitsu.displayScore(Track(syncId = TrackerIds.KITSU, score = 8f)) })
        assertEquals("15", Track(syncId = TrackerIds.KITSU, score = 7.5f).toKitsuScore())
        assertNull(Track(syncId = TrackerIds.KITSU, score = 0f).toKitsuScore())
    }

    @Test
    fun `reading dates are written and read as Kitsu's timestamps`() {
        val millis = 1_705_276_800_000L

        assertEquals("2024-01-15T00:00:00.000Z", KitsuDateHelper.convert(dateValue = millis, zone = ZoneOffset.UTC))
        assertEquals(millis, KitsuDateHelper.parse(dateString = "2024-01-15T00:00:00.000Z", zone = ZoneOffset.UTC))
        assertNull(KitsuDateHelper.convert(0L))
        assertEquals(0L, KitsuDateHelper.parse(null))
    }

    @Test
    fun `an expired token is refreshed an hour early`() {
        val nowMillis = 1_000_000_000L

        assertFalse(oauth(createdAt = 1_000_000L, expiresIn = 7200L).isExpired(nowMillis))
        assertTrue(oauth(createdAt = 1_000_000L, expiresIn = 3600L).isExpired(nowMillis + 1000L))
    }

    @Test
    fun `tokens and secrets are never printed`() {
        val oauth = oauth(createdAt = 0L, expiresIn = 0L)
        val key = KitsuAlgoliaKeyResponse(KitsuAlgoliaKeyResponse.Media(key = "fake-algolia-key"))

        assertEquals("KitsuOAuth(tokenType=Bearer, createdAt=0, expiresIn=0)", buildString { append(oauth) })
        assertEquals("KitsuAlgoliaKeyResponse(media=Media)", buildString { append(key) })
        assertFalse("test-secret" in OAuthClient(clientId = "test-client", clientSecret = "test-secret").toString())
    }

    private fun oauth(
        createdAt: Long,
        expiresIn: Long,
    ): KitsuOAuth =
        KitsuOAuth(
            accessToken = "fake-token",
            tokenType = "Bearer",
            createdAt = createdAt,
            expiresIn = expiresIn,
            refreshToken = "fake-refresh-token",
        )

    // DecimalFormat follows the default locale, as in J2K.
    private fun <T> withLocale(block: () -> T): T {
        val default = Locale.getDefault()

        Locale.setDefault(Locale.US)

        return try {
            block()
        } finally {
            Locale.setDefault(default)
        }
    }
}
