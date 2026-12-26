package eu.kanade.tachiyomi.ui.main

/** The Extensions tab of Browse, asked open; [isUpdateAllRequested] updates them all. */
data class BrowseExtensionsRequest(
    val isUpdateAllRequested: Boolean = false,
)
