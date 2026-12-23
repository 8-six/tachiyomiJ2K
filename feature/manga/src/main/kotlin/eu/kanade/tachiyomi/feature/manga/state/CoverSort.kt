package eu.kanade.tachiyomi.feature.manga.state

private val NUMBER = Regex("""\d+(?:\.\d+)?""")

/** J2K's order of the trackers' covers. */
enum class CoverSort {
    /** Volumes by number, then seasons, then the rest; unnumbered ones after the numbered ones of their kind. */
    VOLUME,

    /** The preferred cover languages first, in their order, then the others by name; by volume within a language. */
    LANGUAGE,

    /** As the services list them. */
    SOURCE,
}

fun List<EntryCoverChoice>.sortedBy(
    sort: CoverSort,
    languages: List<String> = emptyList(),
): List<EntryCoverChoice> =
    when (sort) {
        CoverSort.SOURCE -> this
        CoverSort.VOLUME -> sortedWith(byVolume)
        CoverSort.LANGUAGE -> sortedWith(byLanguage(languages).then(byVolume))
    }

private val byVolume: Comparator<EntryCoverChoice> =
    compareBy<EntryCoverChoice> { cover ->
        when (cover.type) {
            "volume" -> 0
            "season" -> 1
            else -> 2
        }
    }.thenBy { cover -> cover.number == null }.thenBy { cover -> cover.number ?: 0.0 }

// The first number in an index such as "12", "12.5" or "Vol. 3".
private val EntryCoverChoice.number: Double?
    get() {
        val match = NUMBER.find(index.orEmpty()) ?: return null

        return match.value.toDoubleOrNull()
    }

private fun byLanguage(languages: List<String>): Comparator<EntryCoverChoice> {
    val wanted = languages.map { it.lowercase() }

    return compareBy<EntryCoverChoice> { cover ->
        val language = cover.language?.lowercase()
        val rank = wanted.indexOf(language)

        when {
            rank >= 0 -> rank
            language != null -> wanted.size
            else -> wanted.size + 1
        }
    }.thenBy { cover -> cover.language?.lowercase().orEmpty() }
}
