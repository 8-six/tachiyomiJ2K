package eu.kanade.tachiyomi.data.backup

import android.content.ContentResolver
import android.provider.DocumentsContract
import androidx.core.net.toUri
import java.io.File

internal const val AUTOMATIC_FOLDER = "automatic"

/**
 * The `automatic/` folder under the stored backup location: a picked SAF tree, or J2K's default file path. Android 11+
 * scoped storage refuses that path outside the shared folders, so a path the app cannot write falls back to
 * [fallback], the app's own folder, until the user picks a folder.
 */
internal fun automaticBackupFolder(
    resolver: ContentResolver,
    stored: String,
    fallback: File,
): BackupFolder {
    val uri = stored.toUri()

    return if (uri.scheme == ContentResolver.SCHEME_CONTENT && DocumentsContract.isTreeUri(uri)) {
        SafBackupFolder(resolver, uri)
    } else {
        val folder =
            writableFolder(
                preferred = File(uri.path ?: stored, AUTOMATIC_FOLDER),
                fallback = File(fallback, AUTOMATIC_FOLDER),
            )

        FileBackupFolder(folder)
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
