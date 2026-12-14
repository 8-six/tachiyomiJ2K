package eu.kanade.tachiyomi.domain.library

fun LibrarySearch.matches(entry: LibraryEntry): Boolean = terms.all { term -> term.matches(entry) }

fun LibrarySearch.matching(entries: List<LibraryEntry>): List<LibraryEntry> = entries.filter(::matches)

fun LibrarySearchTerm.matches(entry: LibraryEntry): Boolean {
    val isMatch = if (field == null) matchesAnyField(entry) else fieldMatches(entry, field)

    return if (isNegated) !isMatch else isMatch
}

private fun LibrarySearchTerm.matchesAnyField(entry: LibraryEntry): Boolean =
    LibrarySearchField.entries.any { field -> fieldMatches(entry, field) }

private fun LibrarySearchTerm.fieldMatches(
    entry: LibraryEntry,
    field: LibrarySearchField,
): Boolean {
    val details = entry.details

    return when (field) {
        LibrarySearchField.TITLE -> {
            LibraryText.matchesText(text = entry.title, query = value)
        }

        LibrarySearchField.AUTHOR -> {
            LibraryText.matchesText(text = details.credits.author, query = value)
        }

        LibrarySearchField.ARTIST -> {
            LibraryText.matchesText(text = details.credits.artist, query = value)
        }

        LibrarySearchField.DESCRIPTION -> {
            LibraryText.matchesText(text = details.content.description, query = value)
        }

        LibrarySearchField.TAG -> {
            if (value.isEmpty()) {
                details.content.tags.isEmpty()
            } else {
                details.content.tags.any { tag -> LibraryText.contains(text = tag, query = value) }
            }
        }

        LibrarySearchField.SOURCE -> {
            if (value.isEmpty()) {
                details.source.name.isEmpty()
            } else {
                LibraryText.contains(text = details.source.name, query = value)
            }
        }
    }
}
