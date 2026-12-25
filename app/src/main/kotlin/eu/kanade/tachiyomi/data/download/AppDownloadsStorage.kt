package eu.kanade.tachiyomi.data.download

import android.app.Application
import android.content.Intent
import android.provider.DocumentsContract
import android.util.Log
import androidx.core.net.toUri
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.download.DownloadLayout
import eu.kanade.tachiyomi.core.download.DownloadPath
import eu.kanade.tachiyomi.core.download.DownloadSource
import eu.kanade.tachiyomi.core.download.DownloadStorage
import eu.kanade.tachiyomi.core.download.DownloadUsageScanner
import eu.kanade.tachiyomi.core.download.DownloadWork
import eu.kanade.tachiyomi.core.download.DownloadWorkKey
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.di.IoDispatcher
import eu.kanade.tachiyomi.domain.browse.local.SafTreeLabel
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.feature.downloads.state.DownloadFolderSize
import eu.kanade.tachiyomi.feature.downloads.state.DownloadsFolder
import eu.kanade.tachiyomi.feature.downloads.state.DownloadsStorage
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * The storage screen over the J2K `download_directory` preference and the download storage opened at startup. A
 * new folder is stored with a persistable grant; [DownloadStorageSelector] opens it on the next start.
 */
@Inject
@ContributesBinding(AppScope::class)
@Suppress("LongParameterList") // The storage, its layout, the folder preference and what names an indexed work.
class AppDownloadsStorage(
    private val application: Application,
    private val preferences: Preferences,
    private val storage: DownloadStorage,
    private val layout: DownloadLayout,
    private val downloads: DownloadCoordinator,
    private val library: LibraryRepository,
    private val sources: SourceRegistry,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : DownloadsStorage {
    override val folder: Flow<DownloadsFolder> =
        preferences
            .downloadsDirectory()
            .changes()
            .map { value -> folderOf(value) }
            .flowOn(ioDispatcher)

    override suspend fun isReachable(): Boolean = withContext(ioDispatcher) { storage.isReachable() }

    override suspend fun usage(): List<DownloadFolderSize> =
        withContext(ioDispatcher) {
            DownloadUsageScanner(storage = storage, layout = layout).scan().map { usage ->
                DownloadFolderSize(
                    id = usage.path.value,
                    sourceName = usage.sourceName,
                    workName = usage.workName,
                    bytes = usage.bytes,
                )
            }
        }

    override suspend fun delete(ids: Set<String>) {
        val folders = ids.map { id -> DownloadPath(id.split(PATH_SEPARATOR)) }

        downloads.deleteFolders(folders = folders, resolveWork = ::workOf)
    }

    override suspend fun selectFolder(treeUri: String): Boolean =
        withContext(ioDispatcher) {
            val uri = treeUri.toUri()

            try {
                application.contentResolver.takePersistableUriPermission(uri, GRANT_FLAGS)
                preferences.downloadsDirectory().set(uri.toString())
                true
            } catch (error: SecurityException) {
                Log.w(TAG, "No persistable grant for the picked downloads folder", error)
                false
            }
        }

    // The same rule as DownloadStorageSelector, so the screen names the folder the next start will open.
    private fun folderOf(value: String): DownloadsFolder {
        val wanted =
            canonicalTreeUri(value.toUri())?.takeIf { uri ->
                DocumentsContract.isTreeUri(uri) && hasPersistedTreeGrant(application = application, canonical = uri)
            }

        val active = (storage as? SafDownloadStorage)?.tree
        val path =
            wanted?.let { uri ->
                val id = DocumentsContract.getTreeDocumentId(uri)

                SafTreeLabel
                    .parse(id)
                    ?.displayName
                    .orEmpty()
                    .ifEmpty { id }
            }

        return DownloadsFolder(path = path, isRestartNeeded = wanted != active)
    }

    private suspend fun workOf(key: DownloadWorkKey): DownloadWork? {
        val name = downloadSourceName(registry = sources, sourceId = key.sourceId)
        val entry = name?.let { library.getWork(WorkKey(sourceId = key.sourceId, path = key.workPath)) }

        return if (name == null || entry == null) {
            null
        } else {
            DownloadWork(
                source = DownloadSource(id = key.sourceId, name = name),
                path = key.workPath,
                title = entry.work.title,
            )
        }
    }

    private companion object {
        const val PATH_SEPARATOR = '/'
        const val TAG = "TachiDownload"
        const val GRANT_FLAGS = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    }
}
