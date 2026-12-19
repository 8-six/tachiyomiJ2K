package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable

/** The work's description as plain text, with its links and, when the setting allows them, its pictures. */
@Immutable
data class EntryDescription(
    val text: String = "",
    val links: List<DescriptionLink> = emptyList(),
    val images: List<String> = emptyList(),
) {
    val isBlank: Boolean
        get() = text.isBlank() && images.isEmpty()

    /** J2K's folded view: every run of white space becomes one space, so the first lines carry more words. */
    val collapsed: String
        get() = text.replace(WHITE_SPACE, " ").trim()

    private companion object {
        val WHITE_SPACE = Regex("\\s+")
    }
}
