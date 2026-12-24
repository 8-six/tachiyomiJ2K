package eu.kanade.tachiyomi.ui.main

/** J2K's extension list, the first page of the Browse sheet, asked open; [isUpdateAllRequested] updates them all. */
data class BrowseSheetRequest(
    val isUpdateAllRequested: Boolean = false,
)
