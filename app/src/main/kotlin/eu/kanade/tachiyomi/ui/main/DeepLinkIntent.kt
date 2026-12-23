package eu.kanade.tachiyomi.ui.main

/**
 * The parts of an incoming intent that choose a screen, read once from the platform intent so the mapping in
 * [requestFor] stays a plain function.
 */
data class DeepLinkIntent(
    val action: String?,
    val query: String? = null,
    val sourceId: Long? = null,
    val sourceName: String? = null,
    /** The package of the only extension a search asks. */
    val extensionFilter: String? = null,
    val entryPath: String? = null,
    val chapterPath: String? = null,
    /** The repository an "add repository" link names. */
    val repoUrl: String? = null,
    val isUpdateAllExtensions: Boolean = false,
)
