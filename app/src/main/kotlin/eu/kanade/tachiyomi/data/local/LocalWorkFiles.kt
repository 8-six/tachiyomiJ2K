package eu.kanade.tachiyomi.data.local

import android.util.Log
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.WorkFileDetails
import eu.kanade.tachiyomi.core.data.WorkFiles
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.di.IoDispatcher
import eu.kanade.tachiyomi.source.local.LocalRoots
import eu.kanade.tachiyomi.source.local.LocalSource
import eu.kanade.tachiyomi.source.model.SManga
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/**
 * Writes the edits of a local title to its details file and cover. A title in a picked folder, which is only read, gets
 * them in the app's own local folder. The edit is already in the database, so a failed write is only logged.
 */
@Inject
@ContributesBinding(AppScope::class)
class LocalWorkFiles(
    localRoots: LocalRoots,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : WorkFiles {
    private val localSource by lazy { LocalSource(roots = localRoots, ioDispatcher = ioDispatcher) }

    override fun isKeptInFiles(key: WorkKey): Boolean = key.sourceId == LocalSource.ID

    override suspend fun saveDetails(
        key: WorkKey,
        details: WorkFileDetails,
    ) {
        write("details") {
            val manga = mangaOf(key = key, details = details)
            val language = localSource.getMangaLang(manga).takeUnless { lang -> lang == UNKNOWN_LANGUAGE }

            localSource.updateMangaInfo(manga = manga, lang = language)
        }
    }

    override suspend fun saveCover(
        key: WorkKey,
        bytes: ByteArray,
    ) {
        write("cover") {
            val manga = SManga.create().apply { url = key.path }

            localSource.updateCover(manga = manga, input = bytes.inputStream()) != null
        }
    }

    private suspend fun write(
        what: String,
        save: () -> Boolean,
    ) {
        withContext(ioDispatcher) {
            try {
                if (!save()) Log.w(TAG, "The $what file of a local title was not written")
            } catch (error: SecurityException) {
                // The grant of a picked folder may be gone.
                Log.w(TAG, "The folder of a local title cannot be read", error)
            }
        }
    }

    @Suppress("DEPRECATION") // The details file is written from genre, which the extension ABI keeps.
    private fun mangaOf(
        key: WorkKey,
        details: WorkFileDetails,
    ): SManga =
        SManga.create().apply {
            url = key.path
            title = details.title
            author = details.author
            artist = details.artist
            description = details.description
            genre = details.genres.joinToString(", ").ifEmpty { null }
            status = details.status
        }

    private companion object {
        const val TAG = "LocalWorkFiles"

        // What Local reports for a title whose details file names no language.
        const val UNKNOWN_LANGUAGE = "other"
    }
}
