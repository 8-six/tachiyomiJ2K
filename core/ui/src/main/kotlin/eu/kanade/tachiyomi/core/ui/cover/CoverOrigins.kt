package eu.kanade.tachiyomi.core.ui.cover

/** The origins of the screens that show covers. A screen with the same work twice adds to it what tells them apart. */
object CoverOrigins {
    const val LIBRARY = "library"
    const val RECENTS = "recents"
    const val BROWSE = "browse"

    /** Global search lies over a source's results, which may show the same work. */
    const val GLOBAL_SEARCH = "browse:search"
}
