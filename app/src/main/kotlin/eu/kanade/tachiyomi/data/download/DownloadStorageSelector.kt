package eu.kanade.tachiyomi.data.download

import android.app.Application
import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.net.toUri
import eu.kanade.tachiyomi.core.download.DownloadStorage
import eu.kanade.tachiyomi.core.download.FileDownloadStorage
import eu.kanade.tachiyomi.core.preferences.Preferences
import java.io.File
import java.util.Locale

/**
 * Picks the downloads folder from the J2K `download_directory` preference: a granted SAF tree URI when present,
 * otherwise the app-private `filesDir/downloads` folder. The selected storage is created when the app graph builds.
 */
class DownloadStorageSelector(
    private val application: Application,
    private val preferences: Preferences,
) {
    fun select(): DownloadStorage =
        selectDownloadStorage(
            application = application,
            preferences = preferences,
            hasPersistedGrant = { canonical ->
                hasPersistedTreeGrant(application = application, canonical = canonical)
            },
        )
}

internal fun selectDownloadStorage(
    application: Application,
    preferences: Preferences,
    hasPersistedGrant: (Uri) -> Boolean,
): DownloadStorage {
    val uri = preferences.downloadsDirectory().get().toUri()
    val canonical = canonicalTreeUri(uri)
    val isGrantedTree =
        canonical != null &&
            uri.scheme.equals(ContentResolver.SCHEME_CONTENT, ignoreCase = true) &&
            DocumentsContract.isTreeUri(canonical) &&
            hasPersistedGrant(canonical)

    return if (isGrantedTree) {
        SafDownloadStorage(application.contentResolver, canonical)
    } else {
        FileDownloadStorage(File(application.filesDir, INTERNAL_DOWNLOADS_DIR))
    }
}

internal fun hasPersistedTreeGrant(
    application: Application,
    canonical: Uri,
): Boolean =
    application.contentResolver.persistedUriPermissions.any { permission ->
        permission.isReadPermission &&
            permission.isWritePermission &&
            canonicalTreeUri(permission.uri) == canonical
    }

internal fun canonicalTreeUri(uri: Uri): Uri? {
    val authority =
        if (uri.scheme.equals(ContentResolver.SCHEME_CONTENT, ignoreCase = true)) {
            uri.authority?.lowercase(Locale.ROOT)
        } else {
            null
        }

    val segments = uri.pathSegments.filter { segment -> segment.isNotEmpty() }

    return if (authority == null || segments.isEmpty()) {
        null
    } else {
        val builder = Uri.Builder().scheme(ContentResolver.SCHEME_CONTENT).authority(authority)

        for (segment in segments) {
            builder.appendPath(segment)
        }

        builder.build()
    }
}

internal const val INTERNAL_DOWNLOADS_DIR = "downloads"
