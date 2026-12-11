package eu.kanade.tachiyomi.ui.recents.upcoming

import eu.kanade.tachiyomi.data.database.models.Chapter
import eu.kanade.tachiyomi.data.database.models.Manga
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.util.chapter.ReleasePrediction
import java.util.concurrent.TimeUnit

// 8SIX -->

/** A library series and the day its next chapter is expected, from its own release history. */
data class UpcomingEntry(
    val manga: Manga,
    val expected: Long,
    val intervalDays: Int,
)

object UpcomingEntries {
    /** Only series expected within this many days are listed. */
    const val HORIZON_DAYS = 60L

    /**
     * Builds the upcoming list for ongoing library manga, soonest first. Hidden (blacklisted)
     * chapters still count as releases: they were published even if the user hid them.
     */
    fun build(
        mangas: List<Manga>,
        chaptersByManga: Map<Long, List<Chapter>>,
        now: Long,
    ): List<UpcomingEntry> {
        val limit = now + TimeUnit.DAYS.toMillis(HORIZON_DAYS)
        return mangas
            .asSequence()
            .filter { it.status == SManga.ONGOING }
            .mapNotNull { manga ->
                val uploads = chaptersByManga[manga.id].orEmpty().map { it.date_upload }
                val expected = ReleasePrediction.predictNext(uploads, now) ?: return@mapNotNull null
                if (expected > limit) return@mapNotNull null
                val interval = ReleasePrediction.medianIntervalDays(uploads) ?: return@mapNotNull null
                UpcomingEntry(manga, expected, interval)
            }.sortedWith(compareBy<UpcomingEntry> { it.expected }.thenBy { it.manga.title.lowercase() })
            .toList()
    }
}
// 8SIX <--
