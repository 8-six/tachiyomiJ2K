package eu.kanade.tachiyomi.feature.manga.state

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.manga.MangaDefaultDispatcher
import kotlinx.coroutines.CoroutineDispatcher

@Inject
class EntryViewModelFactory(
    private val library: LibraryRepository,
    private val editing: LibraryEditingRepository,
    private val coverReader: CoverFileReader,
    private val services: EntryServices,
    @param:MangaDefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
    private val accents: CoverAccents,
) {
    fun create(
        key: WorkKey,
        preview: EntryPreview? = null,
    ): EntryViewModel =
        EntryViewModel(
            key = key,
            library = library,
            editing = editing,
            coverReader = coverReader,
            services = services,
            preview = preview,
            defaultDispatcher = defaultDispatcher,
            accents = accents,
        )
}
