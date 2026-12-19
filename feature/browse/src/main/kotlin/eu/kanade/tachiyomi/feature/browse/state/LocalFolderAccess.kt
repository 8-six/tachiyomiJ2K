package eu.kanade.tachiyomi.feature.browse.state

/** The storage access grants behind Local folders. The app implements it over the content resolver. */
interface LocalFolderAccess {
    /** URIs of the trees this app still holds a persisted read grant for. */
    fun grantedTrees(): Set<String>

    /** Keeps read and write access to the tree [uri] across restarts. False when the system refuses it. */
    fun keep(uri: String): Boolean

    /** Gives the grant back, unless the app still uses the tree for something else, such as downloads. */
    fun release(uri: String)

    /** The document id of the tree, such as "primary:Manga", or null when [uri] is not a tree. */
    fun documentId(uri: String): String?
}
