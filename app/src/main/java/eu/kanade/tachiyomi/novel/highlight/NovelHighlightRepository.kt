package eu.kanade.tachiyomi.novel.highlight

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import eu.kanade.tachiyomi.data.backup.models.BackupHighlight
import eu.kanade.tachiyomi.data.database.DatabaseHelper
import eu.kanade.tachiyomi.data.database.tables.ChapterTable
import eu.kanade.tachiyomi.data.database.tables.HighlightTable
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

// 8SIX -->

/**
 * Highlights of novel chapters, stored in the app database (`highlights`).
 * All methods block; callers use an IO dispatcher.
 */
class NovelHighlightRepository(
    private val db: SupportSQLiteDatabase,
) {
    constructor() : this(Injekt.get<DatabaseHelper>().openHelper.writableDatabase)

    /** A highlight with the name and url of its chapter. */
    data class Entry(
        val highlight: NovelHighlight,
        val chapterName: String,
        val chapterUrl: String,
    )

    /** The highlights of [chapterId], ordered by start offset. */
    fun forChapter(chapterId: Long): List<NovelHighlight> {
        val sql =
            "SELECT ${HighlightTable.COL_ID}, ${HighlightTable.COL_MANGA_ID}, ${HighlightTable.COL_CHAPTER_ID}, " +
                "${HighlightTable.COL_START}, ${HighlightTable.COL_END}, ${HighlightTable.COL_TEXT}, " +
                "${HighlightTable.COL_COLOR}, ${HighlightTable.COL_NOTE}, ${HighlightTable.COL_DATE_CREATED} " +
                "FROM ${HighlightTable.TABLE} WHERE ${HighlightTable.COL_CHAPTER_ID} = ? " +
                "ORDER BY ${HighlightTable.COL_START} ASC, ${HighlightTable.COL_ID} ASC"
        return db.query(sql, arrayOf(chapterId)).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(cursor.readHighlight())
                }
            }
        }
    }

    /**
     * The highlights of [mangaId] with their chapters, in reading order: the chapter's source order
     * descending (source order 0 is the newest chapter), then start offset.
     */
    fun forManga(mangaId: Long): List<Entry> {
        val sql =
            "SELECT h.${HighlightTable.COL_ID}, h.${HighlightTable.COL_MANGA_ID}, h.${HighlightTable.COL_CHAPTER_ID}, " +
                "h.${HighlightTable.COL_START}, h.${HighlightTable.COL_END}, h.${HighlightTable.COL_TEXT}, " +
                "h.${HighlightTable.COL_COLOR}, h.${HighlightTable.COL_NOTE}, h.${HighlightTable.COL_DATE_CREATED}, " +
                "c.${ChapterTable.COL_NAME}, c.${ChapterTable.COL_URL} " +
                "FROM ${HighlightTable.TABLE} h JOIN ${ChapterTable.TABLE} c " +
                "ON c.${ChapterTable.COL_ID} = h.${HighlightTable.COL_CHAPTER_ID} " +
                "WHERE h.${HighlightTable.COL_MANGA_ID} = ? " +
                "ORDER BY c.${ChapterTable.COL_SOURCE_ORDER} DESC, h.${HighlightTable.COL_START} ASC, h.${HighlightTable.COL_ID} ASC"
        return db.query(sql, arrayOf(mangaId)).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        Entry(
                            highlight = cursor.readHighlight(),
                            chapterName = cursor.getString(9).orEmpty(),
                            chapterUrl = cursor.getString(10).orEmpty(),
                        ),
                    )
                }
            }
        }
    }

    /** Inserts [highlight] and returns the new row id. */
    fun insert(highlight: NovelHighlight): Long {
        val values =
            ContentValues(9).apply {
                highlight.id?.let { put(HighlightTable.COL_ID, it) }
                put(HighlightTable.COL_MANGA_ID, highlight.mangaId)
                put(HighlightTable.COL_CHAPTER_ID, highlight.chapterId)
                put(HighlightTable.COL_START, highlight.start)
                put(HighlightTable.COL_END, highlight.end)
                put(HighlightTable.COL_TEXT, highlight.text)
                put(HighlightTable.COL_COLOR, highlight.color)
                if (highlight.note == null) {
                    putNull(HighlightTable.COL_NOTE)
                } else {
                    put(HighlightTable.COL_NOTE, highlight.note)
                }
                put(HighlightTable.COL_DATE_CREATED, highlight.dateCreated)
            }
        return db.insert(HighlightTable.TABLE, SQLiteDatabase.CONFLICT_NONE, values)
    }

    /** Updates the color and note of [highlight], by its id. Does nothing without an id. */
    fun update(highlight: NovelHighlight) {
        val id = highlight.id ?: return
        val values =
            ContentValues(2).apply {
                put(HighlightTable.COL_COLOR, highlight.color)
                if (highlight.note == null) {
                    putNull(HighlightTable.COL_NOTE)
                } else {
                    put(HighlightTable.COL_NOTE, highlight.note)
                }
            }
        db.update(
            HighlightTable.TABLE,
            SQLiteDatabase.CONFLICT_NONE,
            values,
            "${HighlightTable.COL_ID} = ?",
            arrayOf(id),
        )
    }

    /** Deletes the highlight with [id]. */
    fun delete(id: Long) {
        db.delete(HighlightTable.TABLE, "${HighlightTable.COL_ID} = ?", arrayOf(id))
    }

    /**
     * Inserts restored [items] for [mangaId]. Each item's chapter url is mapped to the chapter of this
     * manga; items whose chapter is missing, or that already exist (same chapter, start and end), are skipped.
     */
    fun restore(
        mangaId: Long,
        items: List<BackupHighlight>,
    ) {
        if (items.isEmpty()) return
        val chapterIdByUrl = chapterIdsByUrl(mangaId)
        if (chapterIdByUrl.isEmpty()) return
        val existing = existingHighlightKeys(mangaId)
        items.forEach { item ->
            val chapterId = chapterIdByUrl[item.chapterUrl] ?: return@forEach
            if (!existing.add(Triple(chapterId, item.start, item.end))) return@forEach
            insert(
                NovelHighlight(
                    mangaId = mangaId,
                    chapterId = chapterId,
                    start = item.start,
                    end = item.end,
                    text = item.text,
                    color = item.color,
                    note = item.note,
                    dateCreated = item.dateCreated,
                ),
            )
        }
    }

    private fun chapterIdsByUrl(mangaId: Long): Map<String, Long> {
        val sql =
            "SELECT ${ChapterTable.COL_ID}, ${ChapterTable.COL_URL} FROM ${ChapterTable.TABLE} " +
                "WHERE ${ChapterTable.COL_MANGA_ID} = ?"
        return db.query(sql, arrayOf(mangaId)).use { cursor ->
            buildMap {
                while (cursor.moveToNext()) {
                    cursor.getString(1)?.let { put(it, cursor.getLong(0)) }
                }
            }
        }
    }

    private fun existingHighlightKeys(mangaId: Long): MutableSet<Triple<Long, Int, Int>> {
        val sql =
            "SELECT ${HighlightTable.COL_CHAPTER_ID}, ${HighlightTable.COL_START}, ${HighlightTable.COL_END} " +
                "FROM ${HighlightTable.TABLE} WHERE ${HighlightTable.COL_MANGA_ID} = ?"
        return db.query(sql, arrayOf(mangaId)).use { cursor ->
            buildSet {
                while (cursor.moveToNext()) {
                    add(Triple(cursor.getLong(0), cursor.getInt(1), cursor.getInt(2)))
                }
            }.toMutableSet()
        }
    }

    /** Reads a highlight from columns 0 to 8, the order every query above selects them in. */
    private fun Cursor.readHighlight(): NovelHighlight =
        NovelHighlight(
            id = getLong(0),
            mangaId = getLong(1),
            chapterId = getLong(2),
            start = getInt(3),
            end = getInt(4),
            text = getString(5).orEmpty(),
            color = getInt(6),
            note = getString(7),
            dateCreated = getLong(8),
        )

    companion object {
        fun get(): NovelHighlightRepository = NovelHighlightRepository()
    }
}
// 8SIX <--
