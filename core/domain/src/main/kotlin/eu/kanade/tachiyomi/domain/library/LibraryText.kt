package eu.kanade.tachiyomi.domain.library

import java.text.Normalizer
import java.util.Locale

internal object LibraryText {
    private const val ARTICLE_A_LENGTH = 2
    private const val ARTICLE_AN_LENGTH = 3
    private const val ARTICLE_THE_LENGTH = 4

    fun normalize(value: String): String {
        val decomposed = Normalizer.normalize(value, Normalizer.Form.NFD)
        val folded =
            buildString {
                for (char in decomposed) {
                    if (char.category != CharCategory.NON_SPACING_MARK) {
                        append(char)
                    }
                }
            }

        return folded.lowercase(Locale.ROOT)
    }

    fun contains(
        text: String?,
        query: String,
    ): Boolean = text != null && normalize(text).contains(normalize(query))

    fun matchesText(
        text: String?,
        query: String,
    ): Boolean =
        if (query.isEmpty()) {
            text.isNullOrEmpty()
        } else {
            contains(text = text, query = query)
        }

    fun stripLeadingArticle(title: String): String =
        when {
            title.startsWith("a ", ignoreCase = true) -> title.substring(ARTICLE_A_LENGTH)
            title.startsWith("an ", ignoreCase = true) -> title.substring(ARTICLE_AN_LENGTH)
            title.startsWith("the ", ignoreCase = true) -> title.substring(ARTICLE_THE_LENGTH)
            else -> title
        }

    fun nonBlank(value: String?): String? {
        val trimmed = value?.trim() ?: return null

        return trimmed.takeIf { it.isNotEmpty() }
    }

    /** "slice of life" as "Slice Of Life"; a letter that is already a capital stays one. */
    fun capitalizeWords(value: String): String =
        value.split(" ").joinToString(" ") { word -> word.replaceFirstChar { char -> char.titlecase(Locale.ROOT) } }

    fun personNames(
        author: String?,
        artist: String?,
    ): List<String> {
        val names = mutableListOf<String>()

        for (value in listOfNotNull(author, artist)) {
            for (part in value.split(",", "/", " x ", " - ", ignoreCase = true)) {
                val name = part.trim()

                if (name.isNotEmpty() && name !in names) {
                    names.add(name)
                }
            }
        }

        return names
    }
}
