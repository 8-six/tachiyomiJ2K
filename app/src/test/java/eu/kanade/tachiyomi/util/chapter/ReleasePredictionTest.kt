package eu.kanade.tachiyomi.util.chapter

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.concurrent.TimeUnit

class ReleasePredictionTest {
    private val day = TimeUnit.DAYS.toMillis(1)

    private fun days(vararg d: Long) = d.map { it * day + day / 2 }

    @Test
    fun weeklyReleasesPredictOneWeekAfterTheLatest() {
        val uploads = days(100, 107, 114, 121, 128)
        val predicted = ReleasePrediction.predictNext(uploads, now = 130 * day)
        assertEquals(135L, predicted!! / day)
    }

    @Test
    fun tooLittleHistoryGivesNoPrediction() {
        assertNull(ReleasePrediction.predictNext(days(100, 107, 114), now = 115 * day))
    }

    @Test
    fun chaptersOnTheSameDayCountOnce() {
        assertNull(ReleasePrediction.predictNext(days(100, 100, 100, 107, 107), now = 108 * day))
    }

    @Test
    fun missedPredictionGivesNoPrediction() {
        assertNull(ReleasePrediction.predictNext(days(100, 107, 114, 121, 128), now = 140 * day))
    }

    @Test
    fun veryRareReleasesAreNotPredicted() {
        assertNull(ReleasePrediction.predictNext(days(0, 100, 200, 300, 400).drop(1), now = 401 * day))
    }

    @Test
    fun medianIgnoresOneLongBreak() {
        val uploads = days(100, 107, 114, 150, 157, 164)
        val predicted = ReleasePrediction.predictNext(uploads, now = 165 * day)
        assertEquals(171L, predicted!! / day)
    }

    // 8SIX -->
    @Test
    fun weeklySeriesIsSkippedEarlyInTheWeek() {
        val uploads = days(100, 107, 114, 121, 128)
        assertEquals(true, ReleasePrediction.isBeforeReleaseWindow(uploads, now = 130 * day))
    }

    @Test
    fun weeklySeriesIsUpdatedNearItsReleaseDay() {
        val uploads = days(100, 107, 114, 121, 128)
        // Expected on day 135, checked from a little before (a quarter of the gap, 1.75 days)
        assertEquals(false, ReleasePrediction.isBeforeReleaseWindow(uploads, now = 133 * day + day / 2))
        assertEquals(false, ReleasePrediction.isBeforeReleaseWindow(uploads, now = 140 * day))
    }

    @Test
    fun seriesWithoutPatternIsNeverSkipped() {
        assertEquals(false, ReleasePrediction.isBeforeReleaseWindow(days(100, 107), now = 108 * day))
        assertEquals(false, ReleasePrediction.isBeforeReleaseWindow(emptyList(), now = 108 * day))
    }

    @Test
    fun dailySeriesIsNeverSkipped() {
        assertEquals(false, ReleasePrediction.isBeforeReleaseWindow(days(100, 101, 102, 103, 104), now = 104 * day + day / 2))
    }
    // 8SIX <--
}
