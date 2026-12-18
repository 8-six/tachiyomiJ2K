package eu.kanade.tachiyomi.feature.manga.state

/** J2K searches at most this many keywords, so a work costs its source a few requests. */
internal const val MAX_SUGGESTION_SEARCHES = 3

private val SpecialCharacters = Regex("""([!~#$%^&*+_|/\\,?:;'"<>(){}\[\]]|\s-|-\s|\s\.|\.\s)""")

private val Spaces = Regex("""\s+""")

private const val MIN_WORD_LENGTH = 3

/** J2K's `suggestionKeywords`: the full titles first, then their distinct words, as search keywords. */
internal fun suggestionKeywords(vararg titles: String?): List<String> = suggestionKeywords(titles.asList())

internal fun suggestionKeywords(titles: List<String?>): List<String> {
    val words = LinkedHashSet<String>()
    val named = titles.filterNotNull().filter { title -> title.isNotBlank() }

    named.forEach { title -> words.add(title.trim()) }
    named.forEach { title ->
        title
            .replace(SpecialCharacters, " ")
            .split(Spaces)
            .map { word -> word.lowercase() }
            .filter { word -> word.length >= MIN_WORD_LENGTH && !word.all(Char::isDigit) }
            .forEach { word -> if (words.none { known -> known.lowercase() == word }) words.add(word) }
    }

    return words.take(MAX_SUGGESTION_SEARCHES)
}
