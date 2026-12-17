package eu.kanade.tachiyomi.data.local

import android.app.Application
import android.provider.DocumentsContract
import androidx.core.net.toUri
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.browse.local.LocalFolderStatus
import eu.kanade.tachiyomi.domain.browse.local.LocalFolders
import eu.kanade.tachiyomi.feature.browse.state.LocalFolderAccess
import eu.kanade.tachiyomi.source.local.LocalFile
import eu.kanade.tachiyomi.source.local.LocalRoots
import java.io.File

/**
 * The roots of the local source, for browsing, the library update and the reader alike: the picked folders that
 * still have a grant, in the order they were added, then the app's own `local` folders as the fallback.
 */
@Inject
@ContributesBinding(AppScope::class)
class AppLocalRoots(
    private val application: Application,
    private val preferences: Preferences,
    private val access: LocalFolderAccess,
    private val cache: DocumentTreeCache,
) : LocalRoots {
    override fun directories(): List<File> = diskDirectories(application)

    override fun trees(): List<LocalFile> {
        val stored = LocalFolders.decode(preferences.localSourceFolders().get())
        val folders = LocalFolders.reconcile(stored = stored, granted = access.grantedTrees())

        return folders.filter { it.status == LocalFolderStatus.OK }.mapNotNull { folder -> root(folder.uri) }
    }

    private fun root(uri: String): LocalFile? =
        access.documentId(uri)?.let { documentId ->
            DocumentTreeFile(
                tree = DocumentTree(resolver = application.contentResolver, tree = uri.toUri(), cache = cache),
                entry =
                    DocumentEntry(
                        documentId = documentId,
                        name = "",
                        mimeType = DIRECTORY,
                        lastModified = 0L,
                        size = 0L,
                    ),
            )
        }

    companion object {
        private const val LOCAL_DIR = "local"
        private const val DIRECTORY = DocumentsContract.Document.MIME_TYPE_DIR

        /** The app's own folders, which need no permission and also take covers and details the source writes. */
        fun diskDirectories(application: Application): List<File> =
            listOfNotNull(
                application.getExternalFilesDir(null)?.resolve(LOCAL_DIR),
                application.filesDir.resolve(LOCAL_DIR),
            ).distinct()
    }
}
