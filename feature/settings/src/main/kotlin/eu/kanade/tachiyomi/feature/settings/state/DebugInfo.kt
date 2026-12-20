package eu.kanade.tachiyomi.feature.settings.state

import androidx.compose.runtime.Immutable

/** What J2K's Debug info page shows about the build and the device; the app reads it. */
@Immutable
data class DebugInfo(
    val versionName: String,
    val buildType: String,
    /** Empty for a local build, which has no commit. */
    val commitSha: String = "",
    /** Null for a debug build, which has no build time. */
    val buildTime: String? = null,
    /** The WebView package's label and version; null when the device has none. */
    val webView: String? = null,
    val abis: List<String> = emptyList(),
    /** The library database file size; null when it cannot be read. */
    val databaseBytes: Long? = null,
    val model: String = "",
    val androidVersion: String = "",
    /** The OneUI version on Samsung devices; null on other devices and when it cannot be read. */
    val oneUiVersion: String? = null,
    /** The MIUI major version on MIUI devices; null on other devices and when it cannot be read. */
    val miuiVersion: String? = null,
)
