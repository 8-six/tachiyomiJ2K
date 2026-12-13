package eu.kanade.tachiyomi.data.database

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import eu.kanade.tachiyomi.data.database.queries.getHistoryByChapterUrl
import eu.kanade.tachiyomi.data.database.tables.ChapterTable
import eu.kanade.tachiyomi.data.database.tables.HistoryTable
import io.requery.android.database.sqlite.SQLiteDatabase
import org.junit.Assert.assertTrue
import org.junit.Test

/** Times the reader's save queries on a large library, using the real schema and SQL. */
class ReaderSaveLatencyTest {
    @Test
    fun saveQueriesStayFastOnLargeDatabase() {
        val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = context.getDatabasePath("latency-test.db").apply { parentFile?.mkdirs() }
        file.delete()
        val db = SQLiteDatabase.openOrCreateDatabase(file, null)
        try {
            db.execSQL("CREATE TABLE mangas (_id INTEGER PRIMARY KEY)")
            db.execSQL(ChapterTable.createTableQuery)
            db.execSQL(ChapterTable.createUrlIndexQuery)
            db.execSQL(ChapterTable.createMangaIdIndexQuery)
            db.execSQL(HistoryTable.createTableQuery)
            db.beginTransaction()
            for (i in 1..200_000) {
                db.execSQL(
                    "INSERT INTO ${ChapterTable.TABLE}(${ChapterTable.COL_ID}, ${ChapterTable.COL_MANGA_ID}, ${ChapterTable.COL_URL}, ${ChapterTable.COL_NAME}, ${ChapterTable.COL_READ}, ${ChapterTable.COL_BOOKMARK}, ${ChapterTable.COL_LAST_PAGE_READ}, ${ChapterTable.COL_PAGES_LEFT}, ${ChapterTable.COL_CHAPTER_NUMBER}, ${ChapterTable.COL_SOURCE_ORDER}, ${ChapterTable.COL_DATE_FETCH}, ${ChapterTable.COL_DATE_UPLOAD}) VALUES (?, ?, ?, 'c', 0, 0, 0, 0, 1, 1, 0, 0)",
                    arrayOf<Any>(i, i / 100, "/chapter/$i"),
                )
                if (i % 4 == 0) {
                    db.execSQL(
                        "INSERT INTO ${HistoryTable.TABLE}(${HistoryTable.COL_CHAPTER_ID}, ${HistoryTable.COL_LAST_READ}, ${HistoryTable.COL_TIME_READ}) VALUES (?, 1, 1)",
                        arrayOf<Any>(i),
                    )
                }
            }
            db.setTransactionSuccessful()
            db.endTransaction()

            val timings = mutableListOf<Long>()
            repeat(20) { n ->
                val id = 4 * (n + 1) * 1000
                val start = System.nanoTime()
                db.beginTransaction()
                db.execSQL(
                    "UPDATE ${ChapterTable.TABLE} SET ${ChapterTable.COL_READ} = 1, ${ChapterTable.COL_LAST_PAGE_READ} = 3, ${ChapterTable.COL_PAGES_LEFT} = 7 WHERE ${ChapterTable.COL_ID} = ?",
                    arrayOf<Any>(id),
                )
                db.rawQuery(getHistoryByChapterUrl(), arrayOf("/chapter/$id")).use { it.moveToFirst() }
                db.execSQL(
                    "UPDATE ${HistoryTable.TABLE} SET ${HistoryTable.COL_LAST_READ} = 2 WHERE ${HistoryTable.COL_CHAPTER_ID} = ?",
                    arrayOf<Any>(id),
                )
                db.setTransactionSuccessful()
                db.endTransaction()
                timings += (System.nanoTime() - start) / 1_000_000
            }
            val worst = timings.max()
            println("READER_SAVE_LATENCY_MS worst=$worst all=$timings")
            assertTrue("save took $worst ms on 200k chapters", worst < 100)
        } finally {
            db.close()
            file.delete()
        }
    }
}
