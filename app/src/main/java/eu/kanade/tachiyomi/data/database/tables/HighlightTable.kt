package eu.kanade.tachiyomi.data.database.tables

// 8SIX -->

/** Highlighted passages and notes in novel chapters. Offsets count characters of the chapter's plain text. */
object HighlightTable {
    const val TABLE = "highlights"

    const val COL_ID = "_id"

    const val COL_MANGA_ID = "manga_id"

    const val COL_CHAPTER_ID = "chapter_id"

    const val COL_START = "start_offset"

    const val COL_END = "end_offset"

    /** The highlighted text when it was saved, so a highlight still reads right if the chapter text changes. */
    const val COL_TEXT = "text"

    const val COL_COLOR = "color"

    const val COL_NOTE = "note"

    const val COL_DATE_CREATED = "date_created"

    val createTableQuery: String
        get() =
            """CREATE TABLE $TABLE(
            $COL_ID INTEGER NOT NULL PRIMARY KEY,
            $COL_MANGA_ID INTEGER NOT NULL,
            $COL_CHAPTER_ID INTEGER NOT NULL,
            $COL_START INTEGER NOT NULL,
            $COL_END INTEGER NOT NULL,
            $COL_TEXT TEXT NOT NULL,
            $COL_COLOR INTEGER NOT NULL DEFAULT 0,
            $COL_NOTE TEXT,
            $COL_DATE_CREATED INTEGER NOT NULL DEFAULT 0,
            FOREIGN KEY($COL_MANGA_ID) REFERENCES ${MangaTable.TABLE} (${MangaTable.COL_ID})
            ON DELETE CASCADE,
            FOREIGN KEY($COL_CHAPTER_ID) REFERENCES ${ChapterTable.TABLE} (${ChapterTable.COL_ID})
            ON DELETE CASCADE
            )"""

    val createChapterIdIndexQuery: String
        get() = "CREATE INDEX ${TABLE}_${COL_CHAPTER_ID}_index ON $TABLE($COL_CHAPTER_ID)"

    val createMangaIdIndexQuery: String
        get() = "CREATE INDEX ${TABLE}_${COL_MANGA_ID}_index ON $TABLE($COL_MANGA_ID)"
}
// 8SIX <--
