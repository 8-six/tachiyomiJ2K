package eu.kanade.tachiyomi.data.database

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import eu.kanade.tachiyomi.data.database.tables.CategoryTable
import eu.kanade.tachiyomi.data.database.tables.ChapterTable
import eu.kanade.tachiyomi.data.database.tables.HighlightTable
import eu.kanade.tachiyomi.data.database.tables.HistoryTable
import eu.kanade.tachiyomi.data.database.tables.MangaCategoryTable
import eu.kanade.tachiyomi.data.database.tables.MangaTable
import eu.kanade.tachiyomi.data.database.tables.MergedMangaTable
import eu.kanade.tachiyomi.data.database.tables.NovelPluginStorageTable
import eu.kanade.tachiyomi.data.database.tables.TrackTable
import timber.log.Timber
import java.io.File

class DbOpenCallback(
    // 8SIX -->
    private val context: Context? = null,
    // 8SIX <--
) : SupportSQLiteOpenHelper.Callback(DATABASE_VERSION) {
    companion object {
        /**
         * Name of the database file.
         */
        const val DATABASE_NAME = "tachiyomi.db"

        /**
         * Version of the database.
         */
        const val DATABASE_VERSION = 30
    }

    override fun onOpen(db: SupportSQLiteDatabase) {
        super.onOpen(db)
        setPragma(db, "foreign_keys = ON")
        setPragma(db, "journal_mode = WAL")
        setPragma(db, "synchronous = NORMAL")
    }

    private fun setPragma(
        db: SupportSQLiteDatabase,
        pragma: String,
    ) {
        val cursor = db.query("PRAGMA $pragma")
        cursor.moveToFirst()
        cursor.close()
    }

    override fun onCreate(db: SupportSQLiteDatabase) =
        with(db) {
            execSQL(MangaTable.createTableQuery)
            execSQL(ChapterTable.createTableQuery)
            execSQL(TrackTable.createTableQuery)
            execSQL(CategoryTable.createTableQuery)
            execSQL(MangaCategoryTable.createTableQuery)
            execSQL(HistoryTable.createTableQuery)
            execSQL(MergedMangaTable.createTableQuery)
            // 8SIX -->
            execSQL(HighlightTable.createTableQuery)
            execSQL(NovelPluginStorageTable.createTableQuery)
            // 8SIX <--

            // DB indexes
            execSQL(MangaTable.createUrlIndexQuery)
            execSQL(MangaTable.createLibraryIndexQuery)
            execSQL(MangaTable.createSourceIndexQuery)
            execSQL(ChapterTable.createMangaIdIndexQuery)
            execSQL(ChapterTable.createUnreadChaptersIndexQuery)
            execSQL(ChapterTable.createUrlIndexQuery)
            execSQL(ChapterTable.createDateFetchIndexQuery)
            execSQL(ChapterTable.createReadByScanlatorIndexQuery)
            execSQL(ChapterTable.createBookmarkedIndexQuery)
            execSQL(MangaCategoryTable.createMangaIdIndexQuery)
            execSQL(MangaCategoryTable.createCategoryIdIndexQuery)
            execSQL(HistoryTable.createLastReadIndexQuery)
            execSQL(MergedMangaTable.createMangaIdIndexQuery)
            // 8SIX -->
            execSQL(HighlightTable.createChapterIdIndexQuery)
            execSQL(HighlightTable.createMangaIdIndexQuery)
            // 8SIX <--
        }

    override fun onUpgrade(
        db: SupportSQLiteDatabase,
        oldVersion: Int,
        newVersion: Int,
    ) {
        if (oldVersion < 2) {
            db.execSQL(ChapterTable.sourceOrderUpdateQuery)

            // Fix kissmanga covers after supporting cloudflare
            db.execSQL(
                """UPDATE mangas SET thumbnail_url =
                    REPLACE(thumbnail_url, '93.174.95.110', 'kissmanga.com') WHERE source = 4""",
            )
        }
        if (oldVersion < 3) {
            // Initialize history tables
            db.execSQL(HistoryTable.createTableQuery)
            db.execSQL(HistoryTable.createChapterIdIndexQuery)
        }
        if (oldVersion < 4) {
            db.execSQL(ChapterTable.bookmarkUpdateQuery)
        }
        if (oldVersion < 5) {
            db.execSQL(ChapterTable.addScanlator)
        }
        if (oldVersion < 6) {
            db.execSQL(TrackTable.addTrackingUrl)
        }
        if (oldVersion < 7) {
            db.execSQL(TrackTable.addLibraryId)
        }
        if (oldVersion < 8) {
            db.execSQL("DROP INDEX IF EXISTS mangas_favorite_index")
            db.execSQL(MangaTable.createLibraryIndexQuery)
            db.execSQL(ChapterTable.createUnreadChaptersIndexQuery)
        }
        if (oldVersion < 9) {
            db.execSQL(MangaTable.addHideTitle)
        }
        if (oldVersion < 10) {
            db.execSQL(CategoryTable.addMangaOrder)
        }
        if (oldVersion < 11) {
            db.execSQL(ChapterTable.pagesLeftQuery)
        }
        if (oldVersion < 12) {
            db.execSQL(MangaTable.addDateAddedCol)
        }
        if (oldVersion < 13) {
            db.execSQL(TrackTable.addStartDate)
            db.execSQL(TrackTable.addFinishDate)
        }
        if (oldVersion < 14) {
            db.execSQL(MangaTable.addFilteredScanlators)
        }
        if (oldVersion < 15) {
            db.execSQL(TrackTable.renameTableToTemp)
            db.execSQL(TrackTable.createTableQuery)
            db.execSQL(TrackTable.insertFromTempTable)
            db.execSQL(TrackTable.dropTempTable)
        }
        if (oldVersion < 16) {
            db.execSQL(MangaTable.addUpdateStrategy)
        }
        if (oldVersion < 17) {
            db.execSQL(TrackTable.updateMangaUpdatesScore)
        }
        if (oldVersion < 18) {
            db.execSQL(MangaTable.addMemo)
            db.execSQL(ChapterTable.addMemo)
        }
        if (oldVersion < 19) {
            db.execSQL(TrackTable.addPrivate)
        }
        if (oldVersion < 20) {
            db.execSQL(MangaCategoryTable.createMangaIdIndexQuery)
            db.execSQL(MangaCategoryTable.createCategoryIdIndexQuery)
            db.execSQL(HistoryTable.createLastReadIndexQuery)
            db.execSQL(ChapterTable.createDateFetchIndexQuery)
            db.execSQL(ChapterTable.createReadByScanlatorIndexQuery)
            db.execSQL(ChapterTable.createBookmarkedIndexQuery)
            db.execSQL(ChapterTable.createUrlIndexQuery)
            db.execSQL(MangaTable.createSourceIndexQuery)
            // Redundant with the UNIQUE constraint on history_chapter_id
            db.execSQL(HistoryTable.dropChapterIdIndexQuery)
        }
        if (oldVersion < 21) {
            db.execSQL(MergedMangaTable.createTableQuery)
            db.execSQL(MergedMangaTable.createMangaIdIndexQuery)
        }
        if (oldVersion < 22) {
            db.execSQL(ChapterTable.addBookmarkColor)
        }
        if (oldVersion < 23) {
            db.execSQL(ChapterTable.addBlacklisted)
        }
        if (oldVersion < 24) {
            db.execSQL(MangaTable.addScanlatorPriority)
        }
        if (oldVersion < 25) {
            db.execSQL(MangaTable.addSmartMergeMode)
        }
        if (oldVersion < 26) {
            db.execSQL(CategoryTable.addParentId)
        }
        if (oldVersion < 27) {
            db.execSQL(CategoryTable.addTrackerStatus)
            db.execSQL(CategoryTable.addUpdateInterval)
            db.execSQL(CategoryTable.addUpdateLastRun)
        }
        if (oldVersion < 28) {
            db.execSQL(MangaTable.addPreferredTracker)
        }
        // 8SIX -->
        if (oldVersion < 29) {
            // 0 for existing categories: sorting by date falls back to the creation order (id)
            db.execSQL(CategoryTable.addDateAdded)
            db.execSQL(CategoryTable.addDateModified)
        }
        if (oldVersion < 30) {
            // Novel support: every existing entry and category is manga
            db.execSQL(MangaTable.addContentType)
            db.execSQL(MangaTable.addContentTypeLocked)
            db.execSQL(CategoryTable.addContentType)
            db.execSQL(HighlightTable.createTableQuery)
            db.execSQL(HighlightTable.createChapterIdIndexQuery)
            db.execSQL(HighlightTable.createMangaIdIndexQuery)
            db.execSQL(NovelPluginStorageTable.createTableQuery)
        }
        // 8SIX <--
    }

    // 8SIX -->

    /**
     * SQLite found the file damaged. The default deletes it, losing the library: move it aside and
     * restore the newest snapshot instead (see [DatabaseSnapshots]).
     */
    override fun onCorruption(db: SupportSQLiteDatabase) {
        val context = context
        val path = db.path
        if (context == null || path == null || path == ":memory:") {
            super.onCorruption(db)
            return
        }
        Timber.e("Database file is corrupt: moving it aside")
        runCatching { if (db.isOpen) db.close() }
        DatabaseSnapshots.recover(context, File(path))
    }
    // 8SIX <--

    override fun onConfigure(db: SupportSQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }
}
