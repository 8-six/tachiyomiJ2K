package eu.kanade.tachiyomi.data.backup

import android.content.ContentResolver
import android.provider.DocumentsContract
import androidx.core.net.toUri
import java.io.File

internal const val AUTOMATIC_FOLDER = "automatic"

/** The `automatic/` folder under the stored backup location: a picked SAF tree, or J2K's default file path. */
internal fun automaticBackupFolder(
    resolver: ContentResolver,
    stored: String,
): BackupFolder {
    val uri = stored.toUri()

    return if (uri.scheme == ContentResolver.SCHEME_CONTENT && DocumentsContract.isTreeUri(uri)) {
        SafBackupFolder(resolver, uri)
    } else {
        FileBackupFolder(File(uri.path ?: stored, AUTOMATIC_FOLDER))
    }
}
