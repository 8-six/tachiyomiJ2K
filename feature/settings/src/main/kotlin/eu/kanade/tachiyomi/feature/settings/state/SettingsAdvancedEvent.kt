package eu.kanade.tachiyomi.feature.settings.state

sealed interface SettingsAdvancedEvent {
    /** The Clear WebView data row: asks first, as clearing signs the user out of every source. */
    data object ClearWebViewRequested : SettingsAdvancedEvent

    data object ClearWebViewConfirmed : SettingsAdvancedEvent

    data object ClearWebViewDismissed : SettingsAdvancedEvent

    data object ResultShown : SettingsAdvancedEvent

    /** The Clear database row; the screen hands it to navigation. */
    data object ClearDatabaseOpened : SettingsAdvancedEvent

    data class DohProviderChanged(
        val provider: Int,
    ) : SettingsAdvancedEvent

    /** A blank value restores the default, like the restore button. */
    data class UserAgentChanged(
        val value: String,
    ) : SettingsAdvancedEvent

    data object UserAgentRestored : SettingsAdvancedEvent

    data object DohProviderRestored : SettingsAdvancedEvent

    data object NoticeShown : SettingsAdvancedEvent

    data object ClearCookiesRequested : SettingsAdvancedEvent

    data object ClearCoverCacheRequested : SettingsAdvancedEvent

    data object ClearChapterCacheRequested : SettingsAdvancedEvent

    data object ChapterCacheResultShown : SettingsAdvancedEvent

    /** J2K's Dump crash logs: writes the log file, then the screen opens the share sheet for it. */
    data object DumpLogsRequested : SettingsAdvancedEvent

    /** The share sheet for the dumped log opened. */
    data object LogShared : SettingsAdvancedEvent

    /** The Debug info row; the screen hands it to navigation. */
    data object DebugInfoOpened : SettingsAdvancedEvent

    data class LibraryRefreshRequested(
        val target: LibraryRefreshTarget,
    ) : SettingsAdvancedEvent

    /** J2K's Clean up downloaded chapters dialog: its read and not-in-library options. */
    data class CleanDownloadedChaptersRequested(
        val isDeletingRead: Boolean,
        val isDeletingNonFavorite: Boolean,
    ) : SettingsAdvancedEvent

    /** J2K's "Refresh the download cache" row. */
    data object RefreshDownloadsRequested : SettingsAdvancedEvent

    data object DownloadsFoundShown : SettingsAdvancedEvent

    data object DownloadCleanupResultShown : SettingsAdvancedEvent
}
