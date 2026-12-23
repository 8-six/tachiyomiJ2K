package eu.kanade.tachiyomi.domain.release

import eu.kanade.tachiyomi.domain.library.PublicationStatus
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class ReleasePredictorTest {
    private val today = LocalDate.parse("2026-12-22")
    private val until = LocalDate.parse("2027-02-28")

    @Test
    fun `a weekly work repeats every week with growing numbers`() {
        val forecast = forecast(chapters(first = 41, 28, 21, 14, 7, 0))

        assertEquals(7, forecast.intervalDays)
        assertEquals(ReleaseConfidence.REGULAR, forecast.confidence)
        assertEquals(
            listOf(
                PredictedRelease(date = LocalDate.parse("2026-12-29"), chapterNumber = 46),
                PredictedRelease(date = LocalDate.parse("2027-01-05"), chapterNumber = 47),
            ),
            forecast.releases.take(2),
        )
        assertEquals(LocalDate.parse("2027-02-23"), forecast.releases.last().date)
    }

    @Test
    fun `works that ended or paused have no forecast`() {
        val weekly = chapters(first = 1, 28, 21, 14, 7, 0)
        val expecting =
            PublicationStatus.entries.filter { status -> predict(weekly, status = status) != null }

        assertEquals(listOf(PublicationStatus.UNKNOWN, PublicationStatus.ONGOING), expecting)
    }

    @Test
    fun `fewer than four release days are not enough`() {
        assertNull(predict(emptyList()))
        assertNull(predict(chapters(first = 1, 14, 7, 0)))
        assertNotNull(predict(chapters(first = 1, 21, 14, 7, 0)))
    }

    @Test
    fun `several chapters of one day are one release and set the number step`() {
        val forecast = forecast(chapters(first = 1, 28, 28, 21, 21, 14, 14, 7, 7, 0, 0))

        assertEquals(7, forecast.intervalDays)
        assertEquals(listOf(11, 13, 15), forecast.releases.take(3).map { it.chapterNumber })
    }

    @Test
    fun `one bulk day is not a schedule`() {
        assertNull(predict(List(30) { index -> chapter(number = index + 1.0, daysAgo = 3) }))
    }

    @Test
    fun `the median ignores one long break`() {
        val forecast = forecast(chapters(first = 1, 85, 78, 71, 64, 14, 7, 0))

        assertEquals(7, forecast.intervalDays)
        assertEquals(ReleaseConfidence.REGULAR, forecast.confidence)
    }

    @Test
    fun `only the last eight gaps count`() {
        val slowThenWeekly = chapters(first = 1, 236, 206, 176, 146, 116, 86, 56, 49, 42, 35, 28, 21, 14, 7, 0)

        assertEquals(7, forecast(slowThenWeekly).intervalDays)
    }

    @Test
    fun `an uneven work gets one rough date`() {
        val forecast = forecast(chapters(first = 1, 60, 57, 40, 30, 12, 9))

        assertEquals(ReleaseConfidence.ROUGH, forecast.confidence)
        assertEquals(10, forecast.intervalDays)
        assertEquals(listOf(LocalDate.parse("2026-12-23")), forecast.releases.map { it.date })
    }

    @Test
    fun `a daily work shows only its next date`() {
        val forecast = forecast(chapters(first = 1, 5, 4, 3, 2, 1, 0))

        assertEquals(ReleaseConfidence.REGULAR, forecast.confidence)
        assertEquals(listOf(today.plusDays(1)), forecast.releases.map { it.date })
    }

    @Test
    fun `a release due today stays on today`() {
        val forecast = forecast(chapters(first = 1, 35, 28, 21, 14, 7))

        assertEquals(today, forecast.releases.first().date)
        assertEquals(ReleaseConfidence.REGULAR, forecast.confidence)
    }

    @Test
    fun `a late work moves forward by whole intervals and turns rough after two misses`() {
        val oneMissed = forecast(chapters(first = 1, 38, 31, 24, 17, 10))
        val twoMissed = forecast(chapters(first = 1, 46, 39, 32, 25, 18))

        assertEquals(LocalDate.parse("2026-12-26"), oneMissed.releases.first().date)
        assertEquals(ReleaseConfidence.REGULAR, oneMissed.confidence)
        assertEquals(6, oneMissed.releases.first().chapterNumber)
        assertEquals(listOf(LocalDate.parse("2026-12-25")), twoMissed.releases.map { it.date })
        assertEquals(ReleaseConfidence.ROUGH, twoMissed.confidence)
    }

    @Test
    fun `a work silent for more than three intervals is left out`() {
        assertNotNull(predict(chapters(first = 1, 49, 42, 35, 28, 21)))
        assertNull(predict(chapters(first = 1, 50, 43, 36, 29, 22)))
    }

    @Test
    fun `a daily work may be silent for two weeks`() {
        assertNotNull(predict(chapters(first = 1, 18, 17, 16, 15, 14)))
        assertNull(predict(chapters(first = 1, 19, 18, 17, 16, 15)))
    }

    @Test
    fun `a work slower than two months is left out`() {
        assertNotNull(predict(chapters(first = 1, 186, 124, 62, 0)))
        assertNull(predict(chapters(first = 1, 189, 126, 63, 0)))
    }

    @Test
    fun `a next date after the horizon gives no forecast`() {
        assertNull(predict(chapters(first = 1, 90, 60, 30, 0), until = today.plusDays(29)))
    }

    @Test
    fun `missing and future upload dates are ignored`() {
        val dated = chapters(first = 1, 28, 21, 14, 7)
        val invalid =
            listOf(
                ReleaseChapter(number = 90.0, dateUpload = 0L, dateFetch = 0L),
                ReleaseChapter(number = 91.0, dateUpload = -5L, dateFetch = 0L),
                chapter(number = 92.0, daysAgo = -30),
            )
        val forecast = forecast(dated + invalid)

        assertEquals(7, forecast.intervalDays)
        assertEquals(PredictedRelease(date = today, chapterNumber = 5), forecast.releases.first())
    }

    @Test
    fun `the same chapter from a second group is not a new release`() {
        val first = chapters(first = 1, 28, 21, 14, 7, 0)
        val second = chapters(first = 1, 26, 19, 12, 5)

        assertEquals(forecast(first), forecast(first + second))
    }

    @Test
    fun `numbers that start again in a new season are new releases`() {
        val seasons = chapters(first = 1, 105, 98, 91, 84) + chapters(first = 1, 21, 14, 7, 0)
        val forecast = forecast(seasons)

        assertEquals(7, forecast.intervalDays)
        assertEquals(5, forecast.releases.first().chapterNumber)
    }

    @Test
    fun `without upload dates the chapters later updates found give a rough date`() {
        val added = millis(daysAgo = 40)
        val bulk = List(20) { index -> ReleaseChapter(number = index + 1.0, dateUpload = 0L, dateFetch = added) }
        val found =
            listOf(28, 21, 14, 7, 0).mapIndexed { index, daysAgo ->
                ReleaseChapter(number = index + 21.0, dateUpload = 0L, dateFetch = millis(daysAgo))
            }

        val forecast = forecast(bulk + found, dateAdded = added)

        assertEquals(ReleaseConfidence.ROUGH, forecast.confidence)
        assertEquals(
            listOf(PredictedRelease(date = today.plusDays(7), chapterNumber = 26)),
            forecast.releases,
        )
        assertNull(predict(bulk, dateAdded = added))
    }

    @Test
    fun `the number is left out when it is unknown or does not grow`() {
        val unnumbered = listOf(28, 21, 14, 7, 0).map { daysAgo -> chapter(number = null, daysAgo = daysAgo) }
        val unrecognised = listOf(28, 21, 14, 7, 0).map { daysAgo -> chapter(number = -1.0, daysAgo = daysAgo) }
        val backwards = chapters(first = 10, 28, 21, 14, 7) + chapter(number = 2.5, daysAgo = 0)

        listOf(unnumbered, unrecognised, backwards).forEach { chapters ->
            val release = forecast(chapters).releases.first()

            assertEquals(today.plusDays(7), release.date)
            assertNull(release.chapterNumber)
        }
    }

    @Test
    fun `a decimal chapter is followed by the next whole number`() {
        val forecast = forecast(chapters(first = 10, 28, 21, 14, 7) + chapter(number = 13.5, daysAgo = 0))

        assertEquals(14, forecast.releases.first().chapterNumber)
    }

    @Test
    fun `days follow the time zone`() {
        val lateEvenings =
            listOf(21, 14, 7, 0).mapIndexed { index, daysAgo ->
                chapter(number = index + 1.0, daysAgo = daysAgo)
            }

        // Noon in UTC is already the next day at UTC+14.
        val forecast =
            requireNotNull(
                ReleasePredictor.predict(
                    history = ReleaseHistory(status = 1, dateAdded = 0L, chapters = lateEvenings),
                    today = today.plusDays(1),
                    until = until,
                    zone = ZoneId.of("Pacific/Kiritimati"),
                ),
            )

        assertEquals(LocalDate.parse("2026-12-30"), forecast.releases.first().date)
    }

    private fun forecast(
        chapters: List<ReleaseChapter>,
        dateAdded: Long = 0L,
    ): ReleaseForecast = requireNotNull(predict(chapters, dateAdded = dateAdded))

    @Suppress("LongParameterList") // One default per rule under test.
    private fun predict(
        chapters: List<ReleaseChapter>,
        status: PublicationStatus = PublicationStatus.ONGOING,
        dateAdded: Long = 0L,
        until: LocalDate = this.until,
    ): ReleaseForecast? =
        ReleasePredictor.predict(
            history = ReleaseHistory(status = status.ordinal, dateAdded = dateAdded, chapters = chapters),
            today = today,
            until = until,
            zone = ZoneOffset.UTC,
        )

    private fun chapters(
        first: Int,
        vararg daysAgo: Int,
    ): List<ReleaseChapter> = daysAgo.mapIndexed { index, days -> chapter(number = first + index.toDouble(), days) }

    private fun chapter(
        number: Double?,
        daysAgo: Int,
    ): ReleaseChapter = ReleaseChapter(number = number, dateUpload = millis(daysAgo), dateFetch = 0L)

    private fun millis(daysAgo: Int): Long =
        today
            .minusDays(daysAgo.toLong())
            .atTime(12, 0)
            .toInstant(ZoneOffset.UTC)
            .toEpochMilli()
}
