package eu.kanade.tachiyomi.data.local

import android.util.Log
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.di.ApplicationScope
import eu.kanade.tachiyomi.di.IoDispatcher
import eu.kanade.tachiyomi.source.local.LocalRoots
import eu.kanade.tachiyomi.source.local.LocalSource
import eu.kanade.tachiyomi.source.model.SManga
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Local folders of EPUB books were once saved as manga, so they opened in the comic reader with no readable content.
 * At each start, a local work stored as a manga whose folder now reads as a book becomes a novel in place, with its
 * chapters, progress and categories. A work the user locked to a kind keeps it; a work already a novel is skipped.
 */
@Inject
class LocalNovelKindRepair(
    private val editing: LibraryEditingRepository,
    localRoots: LocalRoots,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    @ApplicationScope private val scope: CoroutineScope,
) {
    private val localSource by lazy { LocalSource(roots = localRoots, ioDispatcher = ioDispatcher) }

    fun start() {
        scope.launch { repair() }
    }

    /** The number of works it moved to the novels. */
    suspend fun repair(): Int {
        var converted = 0

        for (key in editing.kinds.unlockedWorks(sourceId = LocalSource.ID, kind = MediaKind.MANGA)) {
            val isBook = isNovel(key.path)
            val isConverted = isBook && editing.kinds.convert(key = key, from = MediaKind.MANGA, to = MediaKind.NOVEL)

            if (isConverted) converted += 1
        }

        return converted
    }

    // A folder that cannot be read now, such as a folder whose grant is gone, stays as it is until a later start.
    @Suppress("TooGenericExceptionCaught")
    private suspend fun isNovel(path: String): Boolean =
        withContext(ioDispatcher) {
            try {
                localSource.isNovel(SManga.create().apply { url = path })
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.w(TAG, "Local folder $path could not be checked", error)
                false
            }
        }

    private companion object {
        const val TAG = "LocalNovelKindRepair"
    }
}
