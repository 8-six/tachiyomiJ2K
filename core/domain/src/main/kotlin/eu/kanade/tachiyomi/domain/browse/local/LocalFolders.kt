package eu.kanade.tachiyomi.domain.browse.local

/** The SAF trees added as Local roots, in the order the user added them. */
object LocalFolders {
    fun add(
        stored: List<String>,
        uri: String,
    ): List<String> = if (uri in stored) stored else stored + uri

    fun remove(
        stored: List<String>,
        uri: String,
    ): List<String> = stored - uri

    /** [granted] is the URIs of the persisted read permissions the system still holds. */
    fun reconcile(
        stored: List<String>,
        granted: Set<String>,
    ): List<LocalFolder> =
        stored.map { uri ->
            LocalFolder(uri = uri, status = if (uri in granted) LocalFolderStatus.OK else LocalFolderStatus.ACCESS_LOST)
        }
}
