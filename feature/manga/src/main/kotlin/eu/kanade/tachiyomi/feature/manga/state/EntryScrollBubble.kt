package eu.kanade.tachiyomi.feature.manga.state

/** The text J2K's fast scroller bubble shows for the list position under the thumb. */
sealed interface EntryScrollBubble {
    data object Top : EntryScrollBubble

    data class Chapter(
        val number: String?,
        val title: String,
    ) : EntryScrollBubble

    data class Volume(
        val number: Int,
    ) : EntryScrollBubble

    data class Season(
        val number: Int,
    ) : EntryScrollBubble

    data class Tens(
        val range: String,
    ) : EntryScrollBubble

    data class Missing(
        val range: String,
    ) : EntryScrollBubble
}

private const val GROUPS_FOR_MULTIPLE = 2
private const val TENS_THRESHOLD = 20
private const val CHAPTERS_PER_TENS = 10

/** J2K's `getScrollType`: groups by volume or season when the names have several, then by tens past 20. */
internal fun scrollMode(chapters: List<EntryChapterRow>): EntryScrollMode {
    val volumes = chapters.mapNotNull { row -> volumeGroup(row.title) }.toSet()
    val seasons = chapters.mapNotNull { row -> seasonGroup(row.title) }.toSet()

    return when {
        volumes.size >= GROUPS_FOR_MULTIPLE -> EntryScrollMode.VOLUME
        seasons.size >= GROUPS_FOR_MULTIPLE -> EntryScrollMode.SEASON
        chapters.size > TENS_THRESHOLD -> EntryScrollMode.TENS_OF_CHAPTERS
        else -> EntryScrollMode.CHAPTER
    }
}

/** The bubble for one chapter row, following J2K's `MangaDetailsAdapter.onCreateBubbleText`. */
internal fun chapterBubble(
    row: EntryChapterRow,
    mode: EntryScrollMode,
): EntryScrollBubble {
    val number = row.number?.toDoubleOrNull()
    val group = groupNumber(row.title)

    return when (mode) {
        EntryScrollMode.VOLUME -> group?.let { EntryScrollBubble.Volume(it) } ?: chapterName(row, number)
        EntryScrollMode.SEASON -> group?.let { EntryScrollBubble.Season(it) } ?: chapterName(row, number)
        EntryScrollMode.TENS_OF_CHAPTERS -> EntryScrollBubble.Tens(tensRange(number))
        EntryScrollMode.CHAPTER -> chapterName(row, number)
    }
}

/** The bubble for a missing-chapters divider, as J2K's `missingChaptersRangeText` writes it. */
internal fun missingBubble(range: ChapterRange): EntryScrollBubble = EntryScrollBubble.Missing(range.label())

/** The bubbles for every lazy list item, matching the order the chapter list lays out rows and gap dividers. */
internal fun scrollBubbles(
    chapters: List<EntryChapterRow>,
    mode: EntryScrollMode,
    leadingItems: Int,
): List<EntryScrollBubble> {
    val bubbles = ArrayList<EntryScrollBubble>(leadingItems + chapters.size + 1)

    repeat(leadingItems) { bubbles.add(EntryScrollBubble.Top) }

    chapters.forEach { row ->
        row.missingBeforeRange?.let { range -> bubbles.add(missingBubble(range)) }
        bubbles.add(chapterBubble(row, mode))
        row.missingAfterRange?.let { range -> bubbles.add(missingBubble(range)) }
    }

    // The list's bottom spacer is the last item.
    bubbles.add(EntryScrollBubble.Top)

    return bubbles
}

/** J2K's `get10sRange`, naming the one ten: 0-9, 10-19 and up. J2K's own names two, past the last chapter. */
internal fun tensRange(number: Double?): String {
    val value = number?.toInt() ?: 0

    if (value < CHAPTERS_PER_TENS) return "0-9"

    val ten = value / CHAPTERS_PER_TENS

    return "${ten}0-${ten}9"
}

private fun chapterName(
    row: EntryChapterRow,
    number: Double?,
): EntryScrollBubble.Chapter =
    if (number != null && number > 0.0) {
        EntryScrollBubble.Chapter(number = row.number, title = row.title)
    } else {
        EntryScrollBubble.Chapter(number = null, title = row.title)
    }
