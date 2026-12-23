package eu.kanade.tachiyomi.data.browse

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.di.ApplicationScope
import eu.kanade.tachiyomi.feature.browse.state.BrowseDownloads
import eu.kanade.tachiyomi.feature.library.state.LibraryDownloads
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Deletes a work's downloads as the library's "Remove" does, unless the work was added again meanwhile. */
@Inject
@ContributesBinding(AppScope::class)
class AppBrowseDownloads(
    private val library: LibraryRepository,
    private val downloads: LibraryDownloads,
    @param:ApplicationScope private val scope: CoroutineScope,
) : BrowseDownloads {
    override fun deleteRemoved(key: WorkKey) {
        scope.launch {
            val isBack = library.getWork(key)?.run { work.isFavorite } == true

            if (!isBack) downloads.deleteDownloads(setOf(key))
        }
    }
}
