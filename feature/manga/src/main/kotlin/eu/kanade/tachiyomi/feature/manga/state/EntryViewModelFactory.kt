package eu.kanade.tachiyomi.feature.manga.state

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.domain.WorkKey

@Inject
class EntryViewModelFactory(
    private val library: LibraryRepository,
) {
    fun create(key: WorkKey): EntryViewModel = EntryViewModel(key, library)
}
