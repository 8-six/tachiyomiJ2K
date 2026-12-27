package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.download.ChapterDownload
import eu.kanade.tachiyomi.domain.download.ChapterDownloadAction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

internal class FakeEntryDownloads : EntryDownloads {
    val states = MutableStateFlow<Map<String, ChapterDownload>>(emptyMap())
    val runs = mutableListOf<Pair<List<String>, ChapterDownloadAction>>()

    val removed = mutableListOf<List<String>>()

    override suspend fun deleteRemoved(
        key: WorkKey,
        chapterPaths: List<String>,
    ) {
        removed += chapterPaths
    }

    override fun states(
        key: WorkKey,
        chapterPaths: Set<String>,
    ): Flow<Map<String, ChapterDownload>> = states.map { all -> all.filterKeys { path -> path in chapterPaths } }

    override suspend fun run(
        key: WorkKey,
        chapterPaths: List<String>,
        action: ChapterDownloadAction,
    ) {
        runs += chapterPaths to action
    }
}
