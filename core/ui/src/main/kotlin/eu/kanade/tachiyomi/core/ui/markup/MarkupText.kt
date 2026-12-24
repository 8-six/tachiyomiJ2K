package eu.kanade.tachiyomi.core.ui.markup

import androidx.compose.runtime.Immutable

/** Marked up text as plain text, with its styles, its links and, when asked for, its pictures. */
@Immutable
data class MarkupText(
    val text: String = "",
    val styles: List<MarkupStyle> = emptyList(),
    val links: List<MarkupLink> = emptyList(),
    val images: List<String> = emptyList(),
) {
    val isBlank: Boolean
        get() = text.isBlank() && images.isEmpty()
}
