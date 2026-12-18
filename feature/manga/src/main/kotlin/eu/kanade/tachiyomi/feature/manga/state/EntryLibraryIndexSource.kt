package eu.kanade.tachiyomi.feature.manga.state

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.TrackingRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapLatest

/** The library's index, read again each time the library changes. */
@Inject
class EntryLibraryIndexSource(
    private val library: LibraryRepository,
    private val tracking: TrackingRepository,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    fun index(): Flow<EntryLibraryIndex> =
        library.getLibraryStream().mapLatest { works ->
            EntryLibraryIndex(
                keys = works.mapTo(HashSet()) { work -> work.key },
                titles =
                    works
                        .map { work -> EntryLibraryIndex.normalizedTitle(work.title) }
                        .filterTo(HashSet()) { title -> title.isNotEmpty() },
                mediaIds = tracking.libraryMediaIds(),
            )
        }
}
