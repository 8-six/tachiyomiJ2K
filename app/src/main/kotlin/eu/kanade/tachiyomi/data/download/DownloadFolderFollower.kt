package eu.kanade.tachiyomi.data.download

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Reads the downloads again when the app starts on another [folder] than the one named in [marker], so a chapter left
 * in the old one is not shown as downloaded. As J2K, which renews its cache when the folder changes.
 */
class DownloadFolderFollower(
    private val marker: File,
    private val folder: String,
    private val ioDispatcher: CoroutineDispatcher,
    private val refresh: suspend () -> Int?,
) {
    /** A folder that cannot be read now is left for the next start. */
    suspend fun follow() {
        val known = withContext(ioDispatcher) { if (marker.exists()) marker.readText() else null }

        if (known != folder && refresh() != null) withContext(ioDispatcher) { marker.writeText(folder) }
    }
}
