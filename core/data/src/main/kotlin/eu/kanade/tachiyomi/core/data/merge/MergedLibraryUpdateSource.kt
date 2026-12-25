package eu.kanade.tachiyomi.core.data.merge

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateSource
import eu.kanade.tachiyomi.domain.library.update.SourceChapter
import eu.kanade.tachiyomi.domain.library.update.SourceWorkDetails
import eu.kanade.tachiyomi.domain.library.update.SourceWorkUpdate

/**
 * The installed sources plus [merged], so lookups, refreshes and the library update see merged works as a source
 * that is always there. Asking a merged work's chapters refreshes its members and writes them with the merge.
 */
class MergedLibraryUpdateSource(
    private val sources: LibraryUpdateSource,
    val merged: MergedSource,
    private val mergedName: String,
) : LibraryUpdateSource {
    override fun isAvailable(sourceId: Long): Boolean = sourceId == MERGED_SOURCE_ID || sources.isAvailable(sourceId)

    override fun isMetered(sourceId: Long): Boolean = sourceId != MERGED_SOURCE_ID && sources.isMetered(sourceId)

    override fun sourceName(sourceId: Long): String? =
        if (sourceId == MERGED_SOURCE_ID) mergedName else sources.sourceName(sourceId)

    override fun sourceLanguage(sourceId: Long): String? =
        if (sourceId == MERGED_SOURCE_ID) null else sources.sourceLanguage(sourceId)

    override suspend fun details(key: WorkKey): SourceWorkDetails =
        if (key.sourceId == MERGED_SOURCE_ID) merged.details(key) else sources.details(key)

    override suspend fun chapters(key: WorkKey): List<SourceChapter> =
        if (key.sourceId == MERGED_SOURCE_ID) {
            merged.refresh(key, System.currentTimeMillis())?.chapters.orEmpty()
        } else {
            sources.chapters(key)
        }

    override suspend fun together(key: WorkKey): SourceWorkUpdate? =
        if (key.sourceId == MERGED_SOURCE_ID) null else sources.together(key)
}
