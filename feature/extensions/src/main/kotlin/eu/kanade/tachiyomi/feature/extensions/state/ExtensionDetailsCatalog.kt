package eu.kanade.tachiyomi.feature.extensions.state

import kotlinx.coroutines.flow.Flow

/** The installed extension or plugin behind the details screen; the app backs it with its managers. */
interface ExtensionDetailsCatalog {
    /** The details of [id], again on every change, and null once it is not installed. */
    fun details(id: String): Flow<ExtensionDetails?>

    /** Removes a private copy or a plugin at once; for a shared package, asks Android to uninstall it. */
    suspend fun uninstall(id: String)

    /** Opens Android's app info page of a shared package. */
    fun openAppInfo(id: String)

    /** Shows or hides one source in Browse and global search. */
    suspend fun setSourceEnabled(
        sourceId: Long,
        isEnabled: Boolean,
    )

    /** Shows or hides every source of the extension at once. */
    suspend fun setSourcesEnabled(
        sourceIds: Collection<Long>,
        isEnabled: Boolean,
    )

    /** Removes the cookies of [urls] and returns how many cookies were removed. */
    suspend fun clearCookies(urls: List<String>): Int

    /** Opens [url] in the browser. */
    fun openUrl(url: String)
}
