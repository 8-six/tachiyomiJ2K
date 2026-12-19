package eu.kanade.tachiyomi.feature.reader.novel.state

import eu.kanade.tachiyomi.core.data.HighlightRecord
import eu.kanade.tachiyomi.core.domain.WorkKey

/** Highlights kept in a list, ordered by chapter path and start. */
internal class InMemoryHighlightStore : NovelHighlightStore {
    val saved = mutableListOf<HighlightRecord>()
    private var nextId = 1L

    override suspend fun highlights(key: WorkKey): List<HighlightRecord> =
        saved.filter { it.workKey == key }.sortedWith(compareBy({ it.chapterPath }, { it.start }))

    override suspend fun add(highlight: HighlightRecord): Long {
        val id = nextId++

        saved += highlight.copy(id = id)

        return id
    }

    override suspend fun update(
        id: Long,
        color: Int,
        note: String?,
    ): Boolean {
        val index = saved.indexOfFirst { it.id == id }

        if (index >= 0) saved[index] = saved[index].copy(color = color, note = note)
        return index >= 0
    }

    override suspend fun delete(id: Long): Boolean = saved.removeIf { it.id == id }
}
