package eu.kanade.tachiyomi.feature.extensions.state

import androidx.compose.runtime.Immutable

/** One source of an installed extension or plugin. [baseUrl] is its site, when it has one. */
@Immutable
data class ExtensionSourceInfo(
    val id: Long,
    val name: String,
    val lang: String,
    val isConfigurable: Boolean,
    val baseUrl: String? = null,
)
