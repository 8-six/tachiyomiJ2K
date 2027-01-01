package eu.kanade.tachiyomi.data.reader

import android.app.Application
import android.util.Log
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.di.IoDispatcher
import eu.kanade.tachiyomi.feature.settings.state.ChapterCacheStore
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/** Settings > Advanced > Clear chapter cache: the online chapters kept on disk and the images of novel chapters. */
@Inject
@ContributesBinding(AppScope::class)
class AppChapterCacheStore(
    application: Application,
    private val diskCache: ReaderDiskCache,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ChapterCacheStore {
    private val files =
        ChapterCacheFiles(roots = listOf(File(application.cacheDir, AppReaderContentLoader.NOVEL_IMAGES_DIR)))

    override suspend fun size(): Long = withContext(ioDispatcher) { diskCache.size() + files.size() }

    override suspend fun clear(): Int? =
        withContext(ioDispatcher) {
            try {
                diskCache.clear() + files.clear()
            } catch (error: IOException) {
                Log.w(TAG, "Cannot clear the chapter cache", error)
                null
            } catch (error: SecurityException) {
                Log.w(TAG, "Cannot clear the chapter cache", error)
                null
            }
        }

    private companion object {
        const val TAG = "ChapterCache"
    }
}
