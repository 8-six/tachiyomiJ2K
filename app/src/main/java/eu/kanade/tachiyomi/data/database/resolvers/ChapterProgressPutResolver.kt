package eu.kanade.tachiyomi.data.database.resolvers

import android.content.ContentValues
import com.pushtorefresh.storio.sqlite.StorIOSQLite
import com.pushtorefresh.storio.sqlite.operations.put.PutResolver
import com.pushtorefresh.storio.sqlite.operations.put.PutResult
import com.pushtorefresh.storio.sqlite.queries.UpdateQuery
import eu.kanade.tachiyomi.data.database.inTransactionReturn
import eu.kanade.tachiyomi.data.database.models.Chapter
import eu.kanade.tachiyomi.data.database.tables.ChapterTable

class ChapterProgressPutResolver(
    private val fields: Map<String, Any>? = null,
) : PutResolver<Chapter>() {
    override fun performPut(
        db: StorIOSQLite,
        chapter: Chapter,
    ) = db.inTransactionReturn {
        val updateQuery = mapToUpdateQuery(chapter)
        val contentValues = mapToContentValues(chapter)

        val numberOfRowsUpdated = db.lowLevel().update(updateQuery, contentValues)
        PutResult.newUpdateResult(numberOfRowsUpdated, updateQuery.table())
    }

    fun mapToUpdateQuery(chapter: Chapter) =
        UpdateQuery
            .builder()
            .table(ChapterTable.TABLE)
            .where("${ChapterTable.COL_ID} = ?")
            .whereArgs(chapter.id)
            .build()

    fun mapToContentValues(chapter: Chapter) =
        ContentValues(6).apply {
            if (fields != null) {
                fields.forEach { (key, value) ->
                    when (value) {
                        is Boolean -> put(key, value)
                        is Int -> put(key, value)
                        else -> error("Unsupported chapter field type")
                    }
                }
                return@apply
            }
            put(ChapterTable.COL_READ, chapter.read)
            put(ChapterTable.COL_BOOKMARK, chapter.bookmark)
            put(ChapterTable.COL_BOOKMARK_COLOR, chapter.bookmark_color)
            put(ChapterTable.COL_BLACKLISTED, chapter.blacklisted)
            put(ChapterTable.COL_LAST_PAGE_READ, chapter.last_page_read)
            put(ChapterTable.COL_PAGES_LEFT, chapter.pages_left)
        }
}
