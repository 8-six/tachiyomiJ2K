package eu.kanade.tachiyomi.domain.library

fun LibrarySearch.matches(entry: LibraryEntry): Boolean {
    val node = expression

    return if (node == null) {
        terms.all { term -> term.matches(entry) }
    } else {
        node.matches(entry)
    }
}

fun LibrarySearch.matching(entries: List<LibraryEntry>): List<LibraryEntry> = entries.filter(::matches)

fun LibrarySearchTerm.matches(entry: LibraryEntry): Boolean {
    val node =
        if (field == null) {
            LibrarySearchNode.General(value)
        } else {
            LibrarySearchNode.Field(field = field, value = value)
        }

    val isMatch = node.matches(entry)

    return if (isNegated) !isMatch else isMatch
}

internal fun LibrarySearchNode.matches(entry: LibraryEntry): Boolean =
    when (this) {
        is LibrarySearchNode.And -> {
            children.all { child -> child.matches(entry) }
        }

        is LibrarySearchNode.Or -> {
            children.any { child -> child.matches(entry) }
        }

        is LibrarySearchNode.Not -> {
            !child.matches(entry)
        }

        is LibrarySearchNode.General -> {
            matchesGeneral(entry = entry, value = value)
        }

        is LibrarySearchNode.Field -> {
            matchesField(entry = entry, field = field, value = value)
        }

        is LibrarySearchNode.Comparison -> {
            matchesComparison(
                entry = entry,
                field = field,
                comparator = comparator,
                value = value,
            )
        }

        LibrarySearchNode.Empty -> {
            true
        }
    }

private fun matchesGeneral(
    entry: LibraryEntry,
    value: String,
): Boolean =
    LibrarySearchField.entries.any { field ->
        !field.isFieldOnly && matchesField(entry = entry, field = field, value = value)
    }
