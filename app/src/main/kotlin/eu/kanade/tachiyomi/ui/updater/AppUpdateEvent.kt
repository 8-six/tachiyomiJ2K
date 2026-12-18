package eu.kanade.tachiyomi.ui.updater

sealed interface AppUpdateEvent {
    data object DownloadClicked : AppUpdateEvent

    data object InstallClicked : AppUpdateEvent

    data object CancelClicked : AppUpdateEvent

    /** Skip, back or a tap outside: J2K's Ignore. */
    data object SkipClicked : AppUpdateEvent
}
