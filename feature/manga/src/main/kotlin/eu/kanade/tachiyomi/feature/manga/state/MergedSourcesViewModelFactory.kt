package eu.kanade.tachiyomi.feature.manga.state

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.MergeRepository
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.download.ChapterDownloadAction
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateSource

@Inject
class MergedSourcesViewModelFactory(
    private val repository: MergeRepository,
    private val sources: LibraryUpdateSource,
    private val refresher: EntryRefresher,
    private val downloads: EntryDownloads,
) {
    fun create(mergeKey: WorkKey): MergedSourcesViewModel =
        MergedSourcesViewModel(
            mergeKey = mergeKey,
            repository = repository,
            sourceName = sources::sourceName,
            sourceLanguage = sources::sourceLanguage,
            refresh = { key -> refresher.refresh(key) },
            deleteDownloads = { paths ->
                if (paths.isNotEmpty()) {
                    downloads.run(key = mergeKey, chapterPaths = paths, action = ChapterDownloadAction.DELETE)
                }
            },
        )

    fun createPick(baseKey: WorkKey): MergePickViewModel =
        MergePickViewModel(
            baseKey = baseKey,
            repository = repository,
            refresh = { key -> refresher.refresh(key) },
        )
}
