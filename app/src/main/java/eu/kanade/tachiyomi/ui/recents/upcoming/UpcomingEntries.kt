package eu.kanade.tachiyomi.ui.recents.upcoming

import com.pushtorefresh.storio.sqlite.queries.RawQuery
import eu.kanade.tachiyomi.data.database.DatabaseHelper
import eu.kanade.tachiyomi.data.database.models.Manga
import eu.kanade.tachiyomi.data.database.tables.ChapterTable
import eu.kanade.tachiyomi.data.database.tables.MangaTable
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.util.chapter.ReleasePrediction
import java.util.concurrent.TimeUnit

// 8SIX -->

/** A library series and the day its next chapter is expected, from its own release history. */
data class UpcomingEntry(
    val manga: Manga,
    val expected: Long,
    val intervalDays: Int,
    /** The chapter expected next: one after the highest recognized number, null when no number is known. */
    val nextChapter: Int? = null,
)

object UpcomingEntries {
    /** Only series expected within this many days are listed. */
    const val HORIZON_DAYS = 60L

    /** Loads and builds the list from the database. Blocking: call it off the main thread. */
    fun load(
        db: DatabaseHelper,
        now: Long,
    ): List<UpcomingEntry> {
        val mangas = db.getFavoriteMangas().executeAsBlocking().filter { it.status == SManga.ONGOING }
        if (mangas.isEmpty()) return emptyList()
        return build(mangas, uploadDates(db), now, latestChapterNumbers(db))
    }

    /**
     * Only the two columns the estimate needs, for ongoing library series: loading full chapter
     * objects for a whole library would allocate hundreds of thousands of them.
     */
    fun uploadDates(
        db: DatabaseHelper,
        onlyOngoing: Boolean = true,
    ): Map<Long, List<Long>> {
        val statusFilter = if (onlyOngoing) "AND M.${MangaTable.COL_STATUS} = ${SManga.ONGOING}" else ""
        val query =
            RawQuery
                .builder()
                .query(
                    """
                    SELECT C.${ChapterTable.COL_MANGA_ID}, C.${ChapterTable.COL_DATE_UPLOAD}
                    FROM ${ChapterTable.TABLE} C
                    JOIN ${MangaTable.TABLE} M ON M.${MangaTable.COL_ID} = C.${ChapterTable.COL_MANGA_ID}
                    WHERE M.${MangaTable.COL_FAVORITE} = 1
                    $statusFilter
                    AND C.${ChapterTable.COL_DATE_UPLOAD} > 0
                    """.trimIndent(),
                ).build()
        val result = HashMap<Long, MutableList<Long>>()
        db.lowLevel().rawQuery(query).use { cursor ->
            while (cursor.moveToNext()) {
                result.getOrPut(cursor.getLong(0)) { ArrayList() }.add(cursor.getLong(1))
            }
        }
        return result
    }

    /** The highest recognized chapter number of each ongoing library series, in one grouped query. */
    private fun latestChapterNumbers(db: DatabaseHelper): Map<Long, Float> {
        val query =
            RawQuery
                .builder()
                .query(
                    """
                    SELECT C.${ChapterTable.COL_MANGA_ID}, MAX(C.${ChapterTable.COL_CHAPTER_NUMBER})
                    FROM ${ChapterTable.TABLE} C
                    JOIN ${MangaTable.TABLE} M ON M.${MangaTable.COL_ID} = C.${ChapterTable.COL_MANGA_ID}
                    WHERE M.${MangaTable.COL_FAVORITE} = 1
                    AND M.${MangaTable.COL_STATUS} = ${SManga.ONGOING}
                    AND C.${ChapterTable.COL_CHAPTER_NUMBER} >= 0
                    GROUP BY C.${ChapterTable.COL_MANGA_ID}
                    """.trimIndent(),
                ).build()
        val result = HashMap<Long, Float>()
        db.lowLevel().rawQuery(query).use { cursor ->
            while (cursor.moveToNext()) {
                if (!cursor.isNull(1)) result[cursor.getLong(0)] = cursor.getFloat(1)
            }
        }
        return result
    }

    /** The chapter after [latest], counting whole numbers (after 12.5 comes 13). */
    fun nextChapterAfter(latest: Float?): Int? =
        latest
            ?.takeIf { it >= 0f && it < Int.MAX_VALUE }
            ?.let { kotlin.math.floor(it).toInt() + 1 }

    /**
     * Builds the upcoming list for ongoing library manga, soonest first. Hidden (blacklisted)
     * chapters still count as releases: they were published even if the user hid them.
     *
     * @param uploadsByManga chapter upload timestamps per manga id.
     */
    fun build(
        mangas: List<Manga>,
        uploadsByManga: Map<Long, List<Long>>,
        now: Long,
        latestByManga: Map<Long, Float> = emptyMap(),
    ): List<UpcomingEntry> {
        val limit = now + TimeUnit.DAYS.toMillis(HORIZON_DAYS)
        return mangas
            .asSequence()
            .filter { it.status == SManga.ONGOING }
            .mapNotNull { manga ->
                val uploads = uploadsByManga[manga.id].orEmpty()
                val expected = ReleasePrediction.predictNext(uploads, now) ?: return@mapNotNull null
                if (expected > limit) return@mapNotNull null
                val interval = ReleasePrediction.medianIntervalDays(uploads) ?: return@mapNotNull null
                UpcomingEntry(manga, expected, interval, nextChapterAfter(latestByManga[manga.id]))
            }.sortedWith(compareBy<UpcomingEntry> { it.expected }.thenBy { it.manga.title.lowercase() })
            .toList()
    }
}
// 8SIX <--
