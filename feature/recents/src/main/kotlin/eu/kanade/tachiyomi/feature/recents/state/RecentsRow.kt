package eu.kanade.tachiyomi.feature.recents.state

/** One row of a day. Those after the first row of an item stand under it. */
internal sealed interface RecentsRow {
    val key: String
    val item: RecentsItem

    /** The work with its newest chapter. */
    data class First(
        override val item: RecentsItem,
    ) : RecentsRow {
        override val key: String = item.key
        val chapter: RecentsItemChapter = item.chapters.first()
    }

    /** The work with all the chapters of the day in one line, which opens to a row for each. */
    data class Joined(
        override val item: RecentsItem,
        val isOpen: Boolean,
    ) : RecentsRow {
        override val key: String = item.key
    }

    data class Chapter(
        override val item: RecentsItem,
        val chapter: RecentsItemChapter,
    ) : RecentsRow {
        override val key: String = "${item.key}|${chapter.path}"
    }

    /** Shows the [hidden] chapters that were left out. */
    data class More(
        override val item: RecentsItem,
        val hidden: Int,
    ) : RecentsRow {
        override val key: String = "${item.key}|more"
    }
}

// The first one and two under it.
private const val SHOWN_CHAPTERS = 3

/** The rows of the day. An item in [openKeys] shows every chapter; [isJoined] puts them behind one line. */
internal fun RecentsDay.rows(
    isJoined: Boolean,
    openKeys: Set<String>,
): List<RecentsRow> =
    items.flatMap { item ->
        val isOpen = item.key in openKeys

        when {
            item.chapters.size == 1 -> listOf(RecentsRow.First(item))
            isJoined -> joinedRows(item = item, isOpen = isOpen)
            else -> separateRows(item = item, isOpen = isOpen)
        }
    }

private fun joinedRows(
    item: RecentsItem,
    isOpen: Boolean,
): List<RecentsRow> =
    buildList {
        add(RecentsRow.Joined(item = item, isOpen = isOpen))

        if (isOpen) addAll(item.chapters.map { chapter -> RecentsRow.Chapter(item = item, chapter = chapter) })
    }

private fun separateRows(
    item: RecentsItem,
    isOpen: Boolean,
): List<RecentsRow> {
    val hidden = item.chapters.size - SHOWN_CHAPTERS
    // A row that says one is missing takes the room of the one missing.
    val isCut = !isOpen && hidden > 1
    val shown = if (isCut) item.chapters.take(SHOWN_CHAPTERS) else item.chapters

    return buildList {
        add(RecentsRow.First(item))
        addAll(shown.drop(1).map { chapter -> RecentsRow.Chapter(item = item, chapter = chapter) })

        if (isCut) add(RecentsRow.More(item = item, hidden = hidden))
    }
}
