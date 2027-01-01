package eu.kanade.tachiyomi.feature.extensions.state

import androidx.compose.runtime.Immutable

/**
 * One extension or LNReader plugin. [id] is the package name of an extension and `lnreader:<id>` for a plugin; the
 * install and update dates are milliseconds and 0 when unknown.
 */
@Immutable
data class ExtensionInfo(
    val id: String,
    val name: String,
    val lang: String,
    val versionName: String,
    val state: ExtensionState,
    val kind: ExtensionKind = ExtensionKind.MANGA,
    val iconUrl: String? = null,
    val isNsfw: Boolean = false,
    val installedAt: Long = 0L,
    val updatedAt: Long = 0L,
    /** The website of an extension still to install, which J2K offers to open in the WebView. */
    val websiteUrl: String? = null,
    /** Set for an installed extension that failed to load. */
    val loadError: ExtensionLoadError? = null,
    /** What an installed one offers, each source once. One that did not load has none. */
    val sources: List<ExtensionSourceInfo> = emptyList(),
    /** The index that offers an installed one. */
    val repoUrl: String? = null,
)
