package eu.kanade.tachiyomi.data.local

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import androidx.core.net.toUri
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.data.download.canonicalTreeUri
import eu.kanade.tachiyomi.feature.browse.state.LocalFolderAccess

/** Persisted storage access grants of the content resolver. */
@Inject
@ContributesBinding(AppScope::class)
class AndroidLocalFolderAccess(
    private val application: Application,
    private val preferences: Preferences,
) : LocalFolderAccess {
    override fun grantedTrees(): Set<String> =
        application.contentResolver.persistedUriPermissions
            .filter { permission -> permission.isReadPermission }
            .mapTo(mutableSetOf()) { permission -> permission.uri.toString() }

    override fun keep(uri: String): Boolean {
        val tree = uri.toUri()

        return DocumentsContract.isTreeUri(tree) && (take(tree, READ_WRITE) || take(tree, READ))
    }

    override fun release(uri: String) {
        val tree = uri.toUri()
        val downloads = canonicalTreeUri(preferences.downloadsDirectory().get().toUri())

        // The downloads folder can be the same tree; its grant must stay.
        if (downloads != null && downloads == canonicalTreeUri(tree)) return

        try {
            application.contentResolver.releasePersistableUriPermission(tree, READ)
        } catch (error: SecurityException) {
            Log.w(TAG, "No grant to release for $uri", error)
        }
    }

    override fun documentId(uri: String): String? {
        val tree = uri.toUri()

        return if (DocumentsContract.isTreeUri(tree)) DocumentsContract.getTreeDocumentId(tree) else null
    }

    private fun take(
        tree: Uri,
        flags: Int,
    ): Boolean =
        try {
            application.contentResolver.takePersistableUriPermission(tree, flags)
            true
        } catch (error: SecurityException) {
            Log.w(TAG, "The system kept no grant for $tree", error)
            false
        }

    private companion object {
        const val TAG = "LocalFolderAccess"
        const val READ = Intent.FLAG_GRANT_READ_URI_PERMISSION
        const val READ_WRITE = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    }
}
