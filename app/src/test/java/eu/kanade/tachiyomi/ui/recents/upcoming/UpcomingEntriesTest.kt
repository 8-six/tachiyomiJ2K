package eu.kanade.tachiyomi.ui.recents.upcoming

import eu.kanade.tachiyomi.data.database.models.Manga
import eu.kanade.tachiyomi.source.model.SManga
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.concurrent.TimeUnit

// 8SIX -->
class UpcomingEntriesTest {
    private val day = TimeUnit.DAYS.toMillis(1)
    private val now = 130 * day

    private fun manga(
        id: Long,
        title: String,
        status: Int = SManga.ONGOING,
    ) = Manga.create("/$id", title).also {
        it.id = id
        it.status = status
    }

    private fun uploads(vararg days: Long) = days.map { d -> d * day + day / 2 }

    @Test
    fun ongoingSeriesAreSortedByExpectedDateWithTheirInterval() {
        val weekly = manga(1, "Weekly")
        val biweekly = manga(2, "Biweekly")
        val entries =
            UpcomingEntries.build(
                listOf(biweekly, weekly),
                mapOf(
                    1L to uploads(100, 107, 114, 121, 128),
                    2L to uploads(72, 86, 100, 114, 128),
                ),
                now,
            )
        assertEquals(listOf("Weekly", "Biweekly"), entries.map { it.manga.title })
        assertEquals(listOf(7, 14), entries.map { it.intervalDays })
        assertEquals(135 * day, entries.first().expected)
    }

    @Test
    fun finishedSeriesAndTooLittleHistoryAreLeftOut() {
        val completed = manga(1, "Done", SManga.COMPLETED)
        val young = manga(2, "Young")
        val entries =
            UpcomingEntries.build(
                listOf(completed, young),
                mapOf(1L to uploads(100, 107, 114, 121, 128), 2L to uploads(121, 128)),
                now,
            )
        assertEquals(emptyList<UpcomingEntry>(), entries)
    }

    @Test
    fun `next chapter follows the highest whole number`() {
        assertEquals(13, UpcomingEntries.nextChapterAfter(12f))
        assertEquals(13, UpcomingEntries.nextChapterAfter(12.5f))
        assertEquals(1, UpcomingEntries.nextChapterAfter(0f))
        assertEquals(null, UpcomingEntries.nextChapterAfter(null))
        assertEquals(null, UpcomingEntries.nextChapterAfter(-1f))
    }
}
// 8SIX <--
