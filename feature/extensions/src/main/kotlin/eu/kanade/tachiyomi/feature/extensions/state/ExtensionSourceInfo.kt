package eu.kanade.tachiyomi.feature.extensions.state

import androidx.compose.runtime.Immutable

/** One source of an installed extension or plugin; a hidden source stays out of Browse and global search. */
@Immutable
data class ExtensionSourceInfo(
    val id: Long,
    val name: String,
    val lang: String,
    val isEnabled: Boolean,
    val isConfigurable: Boolean,
)
