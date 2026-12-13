package eu.kanade.tachiyomi.data.database.resolvers

import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.test.platform.app.InstrumentationRegistry
import com.pushtorefresh.storio.sqlite.impl.DefaultStorIOSQLite
import eu.kanade.tachiyomi.data.database.models.ChapterImpl
import io.requery.android.database.sqlite.RequerySQLiteOpenHelperFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/** Runs the production resolver against a private in-memory SQLite database. */
class ReaderChapterPersistenceTest {
    private fun createHelper(): SupportSQLiteOpenHelper {
        val config =
            SupportSQLiteOpenHelper.Configuration
                .builder(InstrumentationRegistry.getInstrumentation().targetContext)
                .name(null)
                .callback(
                    object : SupportSQLiteOpenHelper.Callback(1) {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            db.execSQL(
                                "CREATE TABLE chapters (_id INTEGER PRIMARY KEY, read INTEGER, bookmark INTEGER, bookmark_color INTEGER, blacklisted INTEGER, last_page_read INTEGER, pages_left INTEGER)",
                            )
                        }

                        override fun onUpgrade(
                            db: SupportSQLiteDatabase,
                            oldVersion: Int,
                            newVersion: Int,
                        ) = Unit
                    },
                ).build()
        return RequerySQLiteOpenHelperFactory().create(config)
    }

    @Test
    fun testConcurrentProgressAndBookmarkWritesPreserveBoth() {
        val helper = createHelper()
        val sqlite = helper.writableDatabase
        val store = DefaultStorIOSQLite.builder().sqliteOpenHelper(helper).build()
        val executor = Executors.newFixedThreadPool(2)
        try {
            repeat(30) {
                sqlite.execSQL("DELETE FROM chapters")
                sqlite.execSQL("INSERT INTO chapters VALUES (1, 0, 0, 0, 1, 0, 10)")
                val progress =
                    ChapterImpl().apply {
                        id = 1
                        read = true
                        last_page_read = 5
                        pages_left = 5
                    }
                val bookmark =
                    ChapterImpl().apply {
                        id = 1
                        this.bookmark = true
                        bookmark_color = 42
                    }
                val barrier = CyclicBarrier(2)
                val progressWrite =
                    executor.submit {
                        barrier.await(10, TimeUnit.SECONDS)
                        ChapterProgressPutResolver(ReaderChapterUpdate.progress(progress)).performPut(store, progress)
                    }
                val bookmarkWrite =
                    executor.submit {
                        barrier.await(10, TimeUnit.SECONDS)
                        ChapterProgressPutResolver(ReaderChapterUpdate.bookmarkColor(bookmark)).performPut(store, bookmark)
                    }
                progressWrite.get(20, TimeUnit.SECONDS)
                bookmarkWrite.get(20, TimeUnit.SECONDS)
                sqlite
                    .query(
                        "SELECT read, bookmark, bookmark_color, blacklisted, last_page_read, pages_left FROM chapters WHERE _id = 1",
                    ).use { cursor ->
                        assertTrue(cursor.moveToFirst())
                        assertEquals(listOf(1, 1, 42, 1, 5, 5), (0..5).map(cursor::getInt))
                    }
            }
        } finally {
            executor.shutdownNow()
            helper.close()
        }
    }

    @Test
    fun orderedConflictingBookmarkWritesKeepTheLastCommittedValue() {
        val helper = createHelper()
        val sqlite = helper.writableDatabase
        val store = DefaultStorIOSQLite.builder().sqliteOpenHelper(helper).build()
        val executor = Executors.newFixedThreadPool(2)
        try {
            for (lastBookmark in listOf(false, true)) {
                sqlite.execSQL("DELETE FROM chapters")
                sqlite.execSQL("INSERT INTO chapters VALUES (1, 0, 0, 42, 1, 3, 7)")
                val first =
                    ChapterImpl().apply {
                        id = 1
                        bookmark = !lastBookmark
                    }
                val last =
                    ChapterImpl().apply {
                        id = 1
                        bookmark = lastBookmark
                    }
                val firstCommitted = CountDownLatch(1)
                val firstWrite =
                    executor.submit {
                        try {
                            ChapterProgressPutResolver(ReaderChapterUpdate.bookmark(first)).performPut(store, first)
                        } finally {
                            firstCommitted.countDown()
                        }
                    }
                val lastWrite =
                    executor.submit {
                        check(firstCommitted.await(10, TimeUnit.SECONDS))
                        ChapterProgressPutResolver(ReaderChapterUpdate.bookmark(last)).performPut(store, last)
                    }
                firstWrite.get(20, TimeUnit.SECONDS)
                lastWrite.get(20, TimeUnit.SECONDS)
                sqlite.query("SELECT bookmark, bookmark_color, blacklisted, last_page_read FROM chapters WHERE _id = 1").use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals(listOf(if (lastBookmark) 1 else 0, 42, 1, 3), (0..3).map(cursor::getInt))
                }
            }
        } finally {
            executor.shutdownNow()
            helper.close()
        }
    }
}
