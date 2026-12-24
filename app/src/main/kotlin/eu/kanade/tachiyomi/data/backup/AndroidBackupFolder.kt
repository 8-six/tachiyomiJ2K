package eu.kanade.tachiyomi.data.backup

import android.app.Application
import android.content.ContentResolver
import android.provider.DocumentsContract
import androidx.core.net.toUri
import eu.kanade.tachiyomi.data.download.canonicalTreeUri
import eu.kanade.tachiyomi.data.download.hasPersistedTreeGrant
import java.io.File

internal const val AUTOMATIC_FOLDER = "automatic"

/**
 * The `automatic/` folder under the stored backup location: a picked SAF tree, or J2K's default file path. Android 11+
 * scoped storage refuses that path outside the shared folders, so a path the app cannot write falls back to
 * [fallback], the app's own folder, until the user picks a folder. So does a tree with no grant: settings restored from
 * another phone name its folder, which this one was never allowed to use.
 */
internal fun automaticBackupFolder(
    application: Application,
    stored: String,
    fallback: File,
): BackupFolder {
    val uri = stored.toUri()

    val isTree = uri.scheme == ContentResolver.SCHEME_CONTENT && DocumentsContract.isTreeUri(uri)
    val ownFolder = File(fallback, AUTOMATIC_FOLDER)

    return when {
        !isTree -> {
            val preferred = File(uri.path ?: stored, AUTOMATIC_FOLDER)

            FileBackupFolder(writableFolder(preferred = preferred, fallback = ownFolder))
        }

        canonicalTreeUri(uri)?.let { tree -> hasPersistedTreeGrant(application, tree) } == true -> {
            SafBackupFolder(application.contentResolver, uri)
        }

        else -> {
            ownFolder.mkdirs()
            FileBackupFolder(ownFolder)
        }
    }
}

/** [preferred] when the app can create it and write in it, else [fallback]. */
internal fun writableFolder(
    preferred: File,
    fallback: File,
): File {
    val isWritable =
        try {
            (preferred.isDirectory || preferred.mkdirs()) && preferred.canWrite()
        } catch (_: SecurityException) {
            false
        }

    return if (isWritable) preferred else fallback
}
