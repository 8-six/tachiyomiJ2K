package eu.kanade.tachiyomi.feature.manga.state

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.domain.WorkKey

@Inject
class EntrySuggestionsViewModelFactory(
    private val loader: EntrySuggestionsLoader,
    private val editing: LibraryEditingRepository,
    private val libraryIndex: EntryLibraryIndexSource,
) {
    fun create(key: WorkKey): EntrySuggestionsViewModel =
        EntrySuggestionsViewModel(key = key, loader = loader, editing = editing, libraryIndex = libraryIndex.index())

    fun createScreen(request: SuggestionsRequest): SuggestionsViewModel =
        SuggestionsViewModel(
            request = request,
            loader = loader,
            editing = editing,
            libraryIndex = libraryIndex.index(),
        )
}
