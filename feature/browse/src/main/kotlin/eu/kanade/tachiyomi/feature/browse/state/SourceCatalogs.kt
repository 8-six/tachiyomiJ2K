package eu.kanade.tachiyomi.feature.browse.state

/** The sources the browse screen can open; the app binds the installed extensions, plugins and Local. */
fun interface SourceCatalogs {
    /** The source with [sourceId], or null when it is not installed. */
    fun catalog(sourceId: Long): SourceCatalog?
}
