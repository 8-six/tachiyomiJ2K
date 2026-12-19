package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.WorkKey

/**
 * What the library holds, to mark suggestions already in it: a source's work by its key, a tracker's entry by the
 * tracker's id of a tracked library work, or by a library title that matches once only letters and digits are kept.
 */
data class EntryLibraryIndex(
    val keys: Set<WorkKey> = emptySet(),
    val titles: Set<String> = emptySet(),
    val mediaIds: Map<Int, Set<Long>> = emptyMap(),
) {
    companion object {
        val EMPTY = EntryLibraryIndex()

        /** J2K's title match: lower case, letters and digits only. */
        fun normalizedTitle(title: String): String = title.lowercase().filter(Char::isLetterOrDigit)
    }
}

fun EntryLibraryIndex.holds(suggestion: EntrySuggestion): Boolean =
    when (val target = suggestion.target) {
        is EntrySuggestionTarget.Work -> {
            target.key in keys
        }

        is EntrySuggestionTarget.Tracker -> {
            target.mediaId in mediaIds[target.trackerId].orEmpty() ||
                EntryLibraryIndex.normalizedTitle(suggestion.title) in titles
        }
    }

/** The same cards, each flagged by whether the library holds its work. */
fun EntryLibraryIndex.mark(suggestions: List<EntrySuggestion>): List<EntrySuggestion> =
    suggestions.map { suggestion -> suggestion.copy(isInLibrary = holds(suggestion)) }
