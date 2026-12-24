package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable

/** The work's description as text, with its styles, links and, when the setting allows them, its pictures. */
@Immutable
data class EntryDescription(
    val text: String = "",
    val styles: List<DescriptionStyle> = emptyList(),
    val links: List<DescriptionLink> = emptyList(),
    val images: List<String> = emptyList(),
) {
    val isBlank: Boolean
        get() = text.isBlank() && images.isEmpty()
}
