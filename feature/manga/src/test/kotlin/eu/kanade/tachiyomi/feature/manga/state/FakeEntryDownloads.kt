package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

internal class FakeEntryDownloads : EntryDownloads {
    val states = MutableStateFlow<Map<String, EntryChapterDownload>>(emptyMap())
    val runs = mutableListOf<Pair<List<String>, EntryDownloadAction>>()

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
    ): Flow<Map<String, EntryChapterDownload>> = states.map { all -> all.filterKeys { path -> path in chapterPaths } }

    override suspend fun run(
        key: WorkKey,
        chapterPaths: List<String>,
        action: EntryDownloadAction,
    ) {
        runs += chapterPaths to action
    }
}
