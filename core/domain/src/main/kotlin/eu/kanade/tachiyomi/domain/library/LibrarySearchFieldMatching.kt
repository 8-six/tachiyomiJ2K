package eu.kanade.tachiyomi.domain.library

internal fun matchesField(
    entry: LibraryEntry,
    field: LibrarySearchField,
    value: String,
): Boolean =
    when (field) {
        LibrarySearchField.TITLE -> {
            LibraryText.matchesText(text = entry.title, query = value)
        }

        LibrarySearchField.AUTHOR -> {
            LibraryText.matchesText(text = entry.details.credits.author, query = value)
        }

        LibrarySearchField.ARTIST -> {
            LibraryText.matchesText(text = entry.details.credits.artist, query = value)
        }

        LibrarySearchField.DESCRIPTION -> {
            LibraryText.matchesText(text = entry.details.content.description, query = value)
        }

        LibrarySearchField.TAG -> {
            matchesTag(entry = entry, value = value)
        }

        LibrarySearchField.SOURCE -> {
            matchesSourceField(entry = entry, value = value)
        }

        LibrarySearchField.LANGUAGE -> {
            LibraryText.matchesText(text = entry.details.source.languageTag, query = value)
        }

        LibrarySearchField.SOURCE_ID -> {
            matchesSourceId(entry = entry, value = value)
        }

        LibrarySearchField.SERIES_TYPE -> {
            value.isNotEmpty() && matchesSeriesType(entry = entry, value = value)
        }

        LibrarySearchField.BOOKMARK_COLOR -> {
            matchesBookmarkColor(entry = entry, value = value)
        }
    }

private fun matchesTag(
    entry: LibraryEntry,
    value: String,
): Boolean =
    if (value.isEmpty()) {
        entry.details.content.tags
            .isEmpty()
    } else {
        entry.details.content.tags
            .any { tag -> LibraryText.contains(text = tag, query = value) } ||
            matchesSeriesType(entry = entry, value = value)
    }

private fun matchesSourceField(
    entry: LibraryEntry,
    value: String,
): Boolean =
    if (value.isEmpty()) {
        entry.details.source.name
            .isEmpty()
    } else {
        matchesSourceName(entry = entry, value = value)
    }

private fun matchesSourceId(
    entry: LibraryEntry,
    value: String,
): Boolean {
    val target = value.toLongOrNull()

    return target != null && target == entry.key.sourceId
}

private fun matchesBookmarkColor(
    entry: LibraryEntry,
    value: String,
): Boolean {
    val color = if (value.isEmpty()) null else LibraryBookmarkColors.colorForName(value)

    return when {
        value.isEmpty() -> {
            entry.bookmarkCount == 0
        }

        color == null -> {
            false
        }

        else -> {
            entry.chapters.any { chapter ->
                chapter.isBookmarked && !chapter.isBlacklisted && chapter.bookmarkColor == color
            }
        }
    }
}

private fun matchesSeriesType(
    entry: LibraryEntry,
    value: String,
): Boolean {
    val seriesType = entry.details.publication.seriesType ?: return false

    return LibraryText.contains(text = seriesType.name, query = value)
}

private fun matchesSourceName(
    entry: LibraryEntry,
    value: String,
): Boolean {
    val isNameMatch = LibraryText.contains(text = entry.details.source.name, query = value)
    val isLocalMatch = entry.details.source.isLocal && value.equals("local", ignoreCase = true)

    return isNameMatch || isLocalMatch
}
