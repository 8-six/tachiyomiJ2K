package eu.kanade.tachiyomi.core.track.mangaupdates

/**
 * The HTML of MangaUpdates' titles and descriptions as plain text, in place of J2K's Android
 * `parseAsHtml`: tags are dropped, line breaks and paragraphs kept, entities decoded.
 */
internal object MangaUpdatesText {
    private const val DECIMAL = 10
    private const val HEXADECIMAL = 16

    private val whitespace = Regex("\\s+")
    private val lineBreak = Regex("<br\\s*/?>", RegexOption.IGNORE_CASE)
    private val paragraphEnd = Regex("</p\\s*>", RegexOption.IGNORE_CASE)
    private val tag = Regex("<[^>]*>")
    private val entity = Regex("&(#[0-9]+|#[xX][0-9a-fA-F]+|[a-zA-Z]+);")

    private val namedEntities =
        mapOf(
            "amp" to "&",
            "lt" to "<",
            "gt" to ">",
            "quot" to "\"",
            "apos" to "'",
            "nbsp" to " ",
        )

    fun htmlDecode(html: String): String =
        html
            .replace(regex = whitespace, replacement = " ")
            .replace(regex = lineBreak, replacement = "\n")
            .replace(regex = paragraphEnd, replacement = "\n\n")
            .replace(regex = tag, replacement = "")
            .replace(regex = entity) { match -> decodeEntity(match) }
            .lines()
            .joinToString(separator = "\n") { it.trim() }
            .trim()

    private fun decodeEntity(match: MatchResult): String {
        val name = match.groupValues[1]

        val codePoint =
            when {
                name.startsWith("#x", ignoreCase = true) -> name.drop(2).toIntOrNull(HEXADECIMAL)
                name.startsWith("#") -> name.drop(1).toIntOrNull(DECIMAL)
                else -> return namedEntities[name] ?: match.value
            }

        return if (codePoint != null && Character.isValidCodePoint(codePoint)) {
            String(Character.toChars(codePoint))
        } else {
            match.value
        }
    }
}
