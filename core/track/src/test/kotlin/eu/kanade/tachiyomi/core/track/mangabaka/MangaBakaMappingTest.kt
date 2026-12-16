package eu.kanade.tachiyomi.core.track.mangabaka

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackJson
import eu.kanade.tachiyomi.core.track.TrackStatusLabel
import eu.kanade.tachiyomi.core.track.TrackTestClients
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaTestSupport.USER_AGENT
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaTestSupport.fixture
import eu.kanade.tachiyomi.domain.library.TrackingStatus
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

class MangaBakaMappingTest {
    private val tokyo = ZoneId.of("Asia/Tokyo")

    private fun mangaBaka(scoreType: String? = null): MangaBaka {
        val store = FakeTrackStore()

        if (scoreType != null) {
            store.putString(key = MangaBaka.SCORE_TYPE_KEY, value = scoreType)
        }

        return MangaBaka(
            credentials = TrackCredentials(store),
            client = TrackTestClients.client(),
            userAgent = USER_AGENT,
        )
    }

    private fun item(title: String?): MangaBakaItem =
        MangaBakaItem(
            id = 1L,
            cover = MangaBakaItem.Cover(),
            published = MangaBakaItem.Published(),
            status = "completed",
            type = "manhwa",
            title = title,
        )

    @Test
    fun `the tracker is MangaBaka with J2K's statuses in J2K's order`() {
        val service = mangaBaka()

        assertEquals(TrackerIds.MANGABAKA, service.id)
        assertEquals("MangaBaka", service.name)
        assertTrue(service.supportsReadingDates)
        assertTrue(service.supportsPrivateTracking)
        assertFalse(service.supportsNovels)
        assertEquals(listOf(7, 5, 1, 2, 6, 3, 4), service.statuses)
        assertEquals(MangaBaka.COMPLETED, service.completedStatus)
        assertEquals(MangaBaka.READING, service.readingStatus)
        assertEquals(MangaBaka.PLAN_TO_READ, service.planningStatus)
        assertEquals(MangaBaka.PAUSED, service.onHoldStatus)
        assertEquals(MangaBaka.DROPPED, service.droppedStatus)
        assertEquals(MangaBaka.REREADING, service.rereadingStatus)
    }

    @Test
    fun `status labels follow J2K's status names`() {
        val service = mangaBaka()

        assertEquals(
            listOf(
                TrackStatusLabel.CONSIDERING,
                TrackStatusLabel.PLAN_TO_READ,
                TrackStatusLabel.READING,
                TrackStatusLabel.COMPLETED,
                TrackStatusLabel.REREADING,
                TrackStatusLabel.PAUSED,
                TrackStatusLabel.DROPPED,
            ),
            service.statuses.map(service::statusLabel),
        )
        assertNull(service.statusLabel(0))
    }

    @Test
    fun `global statuses group considering with planned`() {
        val service = mangaBaka()

        assertEquals(
            listOf(
                TrackingStatus.PLANNED,
                TrackingStatus.PLANNED,
                TrackingStatus.READING,
                TrackingStatus.COMPLETED,
                TrackingStatus.REREADING,
                TrackingStatus.ON_HOLD,
                TrackingStatus.DROPPED,
            ),
            service.statuses.map(service::globalStatus),
        )
        assertNull(service.globalStatus(0))
    }

    @Test
    fun `API status names map both ways and unknown ones are refused`() {
        val names =
            mapOf(
                MangaBaka.CONSIDERING to "considering",
                MangaBaka.COMPLETED to "completed",
                MangaBaka.DROPPED to "dropped",
                MangaBaka.PAUSED to "paused",
                MangaBaka.PLAN_TO_READ to "plan_to_read",
                MangaBaka.READING to "reading",
                MangaBaka.REREADING to "rereading",
            )

        names.forEach { (id, name) ->
            assertEquals(name, toApiStatus(id))
            assertEquals(id, statusFromApi(name))
        }

        assertNull(statusFromApi("binge_reading"))
        assertThrows<IllegalArgumentException> { toApiStatus(0) }
    }

    @Test
    fun `the score list is 0 to 100 in the user's steps, STEP_1 by default`() {
        assertEquals((0..100).map(Int::toString), mangaBaka().scoreList())
        assertEquals(MangaBaka.STEP_1, mangaBaka().scoreType)
        assertEquals(listOf("0", "25", "50", "75", "100"), mangaBaka(MangaBaka.STEP_25).scoreList())
        assertEquals(21, mangaBaka(MangaBaka.STEP_5).scoreList().size)
        assertEquals("90", mangaBaka(MangaBaka.STEP_10).scoreList()[9])
        assertEquals(listOf("0", "20", "40", "60", "80", "100"), mangaBaka(MangaBaka.STEP_20).scoreList())
    }

    @Test
    fun `an unknown score type fails as in J2K`() {
        assertThrows<IllegalStateException> { mangaBaka("STEP_3").scoreList() }
    }

    @Test
    fun `a picked index becomes the score it shows`() {
        assertEquals(37f, mangaBaka().indexToScore(37))
        assertEquals(15f, mangaBaka(MangaBaka.STEP_5).indexToScore(3))
        assertEquals(75f, mangaBaka(MangaBaka.STEP_25).indexToScore(3))

        listOf(MangaBaka.STEP_1, MangaBaka.STEP_5, MangaBaka.STEP_10, MangaBaka.STEP_20, MangaBaka.STEP_25)
            .forEach { scoreType ->
                val service = mangaBaka(scoreType)

                service.scoreList().forEachIndexed { index, label ->
                    val track = Track(syncId = TrackerIds.MANGABAKA, score = service.indexToScore(index))

                    assertEquals(label, service.displayScore(track))
                }
            }
    }

    @Test
    fun `scores show as whole numbers and count out of 10 in stats`() {
        val service = mangaBaka()

        assertEquals("85", service.displayScore(Track(syncId = TrackerIds.MANGABAKA, score = 85f)))
        assertEquals("0", service.displayScore(Track(syncId = TrackerIds.MANGABAKA)))
        assertEquals(8.5f, service.get10PointScore(85f))
    }

    @Test
    fun `dates with a time keep their fields as local time and plain dates start the day`() {
        assertEquals(
            LocalDateTime
                .of(2024, 1, 15, 0, 0)
                .atZone(tokyo)
                .toInstant()
                .toEpochMilli(),
            parseMangaBakaDate(date = "2024-01-15T00:00:00Z", zone = tokyo),
        )
        assertEquals(
            LocalDateTime
                .of(2024, 1, 15, 10, 30)
                .atZone(tokyo)
                .toInstant()
                .toEpochMilli(),
            parseMangaBakaDate(date = "2024-01-15T10:30:00Z", zone = tokyo),
        )
        assertEquals(
            LocalDate
                .of(2023, 3, 1)
                .atStartOfDay(tokyo)
                .toInstant()
                .toEpochMilli(),
            parseMangaBakaDate(date = "2023-03-01", zone = tokyo),
        )
        assertEquals(
            LocalDate
                .of(2024, 1, 15)
                .atStartOfDay(tokyo)
                .toInstant()
                .toEpochMilli(),
            parseMangaBakaDate(date = "2024-01-15T09:12:44.531Z", zone = tokyo),
        )
    }

    @Test
    fun `missing or unreadable dates are 0`() {
        assertEquals(0L, parseMangaBakaDate(date = null, zone = tokyo))
        assertEquals(0L, parseMangaBakaDate(date = "", zone = tokyo))
        assertEquals(0L, parseMangaBakaDate(date = "someday", zone = tokyo))
    }

    @Test
    fun `dates are sent as the day in the device's time zone`() {
        val lateEvening =
            LocalDateTime
                .of(2024, 2, 20, 23, 30)
                .atZone(tokyo)
                .toInstant()
                .toEpochMilli()

        assertEquals("2024-02-20", formatMangaBakaDate(epochMillis = lateEvening, zone = tokyo))
        assertEquals("2024-02-20", formatMangaBakaDate(epochMillis = lateEvening + 3_600_000L, zone = ZoneOffset.UTC))
    }

    @Test
    fun `the automatic title prefers English, then the original languages, then the main title`() {
        val dice = TrackJson.decodeFromString<MangaBakaResponse<MangaBakaItem>>(fixture("series_1.json")).data

        assertEquals("DICE", dice.chooseBestTitle())
        assertEquals("다이스", dice.chooseBestTitle(listOf("ko")))
        assertEquals("다이스", dice.chooseBestTitle(listOf("fr", MangaBakaItem.TITLE_NATIVE)))
        assertEquals("DICE", dice.chooseBestTitle(listOf(MangaBakaItem.TITLE_ROMANIZED)))
        assertEquals("DADO : El cubo que cambia todo", dice.chooseBestTitle(listOf("fr", "es")))
        assertEquals("DICE-骰子", dice.chooseBestTitle(listOf("zh")))
    }

    @Test
    fun `without titles the main title is used, and without one a placeholder`() {
        assertEquals("DICE", item(title = "DICE").chooseBestTitle())
        assertEquals("DICE", item(title = "DICE").chooseBestTitle(listOf(MangaBakaItem.TITLE_NATIVE)))
        assertEquals(
            "ID: 1 - Could not find name! (report on the MangaBaka Discord)",
            item(title = " ").chooseBestTitle(),
        )
    }

    @Test
    fun `a token expires a minute early`() {
        val oauth = TrackJson.decodeFromString<MangaBakaOAuth>(fixture("oauth_token.json"))

        assertFalse(oauth.isExpired(oauth.expiresAt - 60))
        assertTrue(oauth.isExpired(oauth.expiresAt - 59))
    }

    @Test
    fun `the User-Agent is J2K's`() {
        assertEquals(
            "Tachiyomi J2K/1.2.3 (eu.kanade.tachiyomi) (Android) (https://github.com/8-six/tachiyomiJ2K)",
            MangaBaka.userAgent(versionName = "1.2.3", applicationId = "eu.kanade.tachiyomi"),
        )
    }
}
