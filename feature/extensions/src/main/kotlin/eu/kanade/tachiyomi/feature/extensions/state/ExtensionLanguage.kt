package eu.kanade.tachiyomi.feature.extensions.state

import androidx.compose.runtime.Immutable

/** The extensions still to install of one language. */
@Immutable
data class ExtensionLanguage(
    val lang: String,
    val items: List<ExtensionInfo>,
) {
    /** What the fold of this language is saved as. */
    val group: String get() = "available:$lang"
}
