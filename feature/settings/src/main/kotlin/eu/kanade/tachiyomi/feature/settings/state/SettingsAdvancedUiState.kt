package eu.kanade.tachiyomi.feature.settings.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults

/** [SettingsAdvancedUiState.clearedCacheFiles] when the chapter cache could not be cleared. */
const val CHAPTER_CACHE_CLEAR_FAILED = -1

@Immutable
data class SettingsAdvancedUiState(
    val isClearWebViewConfirmVisible: Boolean = false,
    val isClearingWebView: Boolean = false,
    /** The result to show once: true cleared, false failed, null nothing to show. */
    val isWebViewCleared: Boolean? = null,
    /** J2K's persisted DoH provider: -1 off, 1..8 the providers of core:network. */
    val dohProvider: Int = SETTINGS_DOH_DISABLED,
    val userAgent: String = PreferenceDefaults.DEFAULT_USER_AGENT,
    val isUserAgentModified: Boolean = false,
    val notice: SettingsAdvancedNotice? = null,
    /** The reader chapter cache size in bytes; null until it is measured. */
    val chapterCacheBytes: Long? = null,
    val isClearingChapterCache: Boolean = false,
    /** The result to show once: the files deleted, [CHAPTER_CACHE_CLEAR_FAILED], null nothing to show. */
    val clearedCacheFiles: Int? = null,
    val isDumpingLogs: Boolean = false,
    /** The content URI of a dumped log to share once; null nothing to share. */
    val sharedLog: String? = null,
    val isCleaningDownloads: Boolean = false,
    /** The folders removed by the last cleanup, shown once; null nothing to show. */
    val cleanedDownloadFolders: Int? = null,
    val isFindingDownloads: Boolean = false,
    /** The downloaded chapters the last refresh found, shown once; null nothing to show. */
    val foundDownloads: Int? = null,
)

const val SETTINGS_DOH_DISABLED = -1
