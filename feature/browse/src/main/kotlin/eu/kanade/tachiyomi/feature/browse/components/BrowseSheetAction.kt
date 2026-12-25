package eu.kanade.tachiyomi.feature.browse.components

/** What something outside Browse asks of its sheet. */
enum class BrowseSheetAction {
    /** Opens it at the extensions. */
    OPEN,

    /** Closes the open sheet, or opens the closed one at the extensions, as J2K's tap on Browse does. */
    TOGGLE,
}
