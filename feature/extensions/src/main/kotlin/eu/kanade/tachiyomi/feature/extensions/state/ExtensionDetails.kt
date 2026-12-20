package eu.kanade.tachiyomi.feature.extensions.state

import androidx.compose.runtime.Immutable

/**
 * An installed extension or plugin as J2K's details screen shows it. [packageName] is the APK's package or the
 * plugin's id. [isShared] is a package Android installed, which only Android can remove; a private copy or a plugin
 * the app removes itself.
 */
@Immutable
data class ExtensionDetails(
    val info: ExtensionInfo,
    val packageName: String,
    val isShared: Boolean,
    val sources: List<ExtensionSourceInfo> = emptyList(),
    val repoUrl: String? = null,
)
