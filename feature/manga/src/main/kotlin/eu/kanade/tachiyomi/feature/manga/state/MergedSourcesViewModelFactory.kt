package eu.kanade.tachiyomi.feature.manga.state

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.MergeRepository
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateSource

@Inject
class MergedSourcesViewModelFactory(
    private val repository: MergeRepository,
    private val sources: LibraryUpdateSource,
) {
    fun create(mergeKey: WorkKey): MergedSourcesViewModel =
        MergedSourcesViewModel(
            mergeKey = mergeKey,
            repository = repository,
            sourceName = { sourceId -> sources.sourceName(sourceId) ?: sourceId.toString() },
        )

    fun createPick(baseKey: WorkKey): MergePickViewModel =
        MergePickViewModel(baseKey = baseKey, repository = repository)
}
