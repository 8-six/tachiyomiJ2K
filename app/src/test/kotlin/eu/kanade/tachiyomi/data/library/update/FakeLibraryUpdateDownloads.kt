package eu.kanade.tachiyomi.data.library.update

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateNewChapters

internal class FakeLibraryUpdateDownloads(
    private val failure: Exception? = null,
) : LibraryUpdateDownloads {
    val downloaded = mutableListOf<List<LibraryUpdateNewChapters>>()
    val removed = mutableListOf<Map<WorkKey, List<String>>>()

    override suspend fun downloadNewChapters(updates: List<LibraryUpdateNewChapters>): Int {
        failure?.let { error -> throw error }
        downloaded.add(updates)

        return updates.sumOf { update -> update.chapterPaths.size }
    }

    override suspend fun deleteRemovedChapters(removed: Map<WorkKey, List<String>>): Int {
        this.removed.add(removed)

        return removed.values.sumOf { paths -> paths.size }
    }
}
