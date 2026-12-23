package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.domain.WorkKey

/**
 * The files a work keeps its own details in. J2K saves an edit of a local title into its folder, so the edit survives a
 * reinstall and other devices read it. Works of other sources have none and are ignored.
 */
interface WorkFiles {
    fun isKeptInFiles(key: WorkKey): Boolean

    suspend fun saveDetails(
        key: WorkKey,
        details: WorkFileDetails,
    )

    suspend fun saveCover(
        key: WorkKey,
        bytes: ByteArray,
    )
}
