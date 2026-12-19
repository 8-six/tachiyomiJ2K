package eu.kanade.tachiyomi.feature.reader.novel.state

import eu.kanade.tachiyomi.core.data.HighlightRecord
import eu.kanade.tachiyomi.core.domain.WorkKey

/** Where the reader keeps a work's highlights and notes. */
interface NovelHighlightStore {
    /** The work's highlights in reading order. */
    suspend fun highlights(key: WorkKey): List<HighlightRecord>

    /** The new highlight's id, or null when its work or chapter is not stored. */
    suspend fun add(highlight: HighlightRecord): Long?

    suspend fun update(
        id: Long,
        color: Int,
        note: String?,
    ): Boolean

    suspend fun delete(id: Long): Boolean
}
