package eu.kanade.tachiyomi.domain.library

/** Groups library works that are the same series added more than once, usually from different sources. */
object LibraryDuplicates {
    private val whitespace = Regex("\\s+")

    /** J2K's rule: the title without case and extra spaces. */
    fun key(title: String): String = title.trim().replace(whitespace, " ").lowercase()

    /**
     * Every group of two or more works of one kind with the same [key], biggest groups first, then by title.
     * A work counts once even when the list has it once per category. Manga and novels never group together.
     */
    fun group(entries: List<LibraryEntry>): List<List<LibraryEntry>> =
        entries
            .distinctBy { entry -> entry.key }
            .filter { entry -> entry.title.isNotBlank() }
            .groupBy { entry -> entry.kind to key(entry.title) }
            .values
            .asSequence()
            .filter { group -> group.size > 1 }
            .map { group -> group.sortedWith(compareBy<LibraryEntry> { it.key.sourceId }.thenBy { it.key.path }) }
            .sortedWith(compareByDescending<List<LibraryEntry>> { it.size }.thenBy { key(it.first().title) })
            .toList()
}
