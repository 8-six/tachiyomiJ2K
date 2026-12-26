package eu.kanade.tachiyomi.feature.browse.components

/** What something outside Browse asks of its tabs. */
enum class BrowsePageRequest {
    EXTENSIONS,

    /** From the sources to the extensions, and from any other tab back to the sources: a tap on Browse itself. */
    TOGGLE,
}
