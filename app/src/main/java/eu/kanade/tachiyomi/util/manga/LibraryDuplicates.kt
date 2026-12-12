package eu.kanade.tachiyomi.util.manga

import eu.kanade.tachiyomi.data.database.models.Manga

// 8SIX -->

/** Groups library entries that are the same series added more than once, usually from different sources. */
object LibraryDuplicates {
    private val whitespace = Regex("\\s+")

    /** Same rule as the browse "Duplicate" badge (case-insensitive title), also ignoring extra spaces. */
    fun key(title: String): String = title.trim().replace(whitespace, " ").lowercase()

    /**
     * Every group of two or more entries with the same title, biggest groups first, then by title.
     * Each entry appears once even if the list has it several times (one row per category).
     */
    fun <T : Manga> group(mangas: List<T>): List<List<T>> =
        mangas
            .distinctBy { it.id }
            .filter { it.title.isNotBlank() }
            .groupBy { key(it.title) }
            .values
            .filter { it.size > 1 }
            .map { group -> group.sortedWith(compareBy<T> { it.source }.thenBy { it.id }) }
            .sortedWith(compareByDescending<List<T>> { it.size }.thenBy { key(it.first().title) })
}
// 8SIX <--
