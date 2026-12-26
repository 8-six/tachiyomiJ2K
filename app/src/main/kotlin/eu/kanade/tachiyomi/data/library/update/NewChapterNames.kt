package eu.kanade.tachiyomi.data.library.update

import android.content.Context
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.domain.chapter.namesNumber
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateNewChapters
import java.text.NumberFormat
import java.util.Locale

private const val MAX_CHAPTERS = 5

/** The first chapter names of one work, then a count of the rest, as J2K's per-work notification lists them. */
internal fun Context.newChapterNames(update: LibraryUpdateNewChapters): String {
    val titles = update.chapterTitles
    val shown = if (titles.size <= MAX_CHAPTERS) titles.size else MAX_CHAPTERS - 1
    val names =
        titles
            .take(shown)
            .mapIndexed { index, title -> chapterName(title, update.chapterNumbers.getOrNull(index)) }
            .joinToString(", ")

    if (shown == titles.size) return names

    val more = titles.size - shown

    return getString(
        R.string.library_update_chapters_and_more,
        names,
        resources.getQuantityString(R.plurals.library_update_more_chapters, more, more),
    )
}

// A novel's titles are often the story's own, which say nothing of which chapter came out.
private fun Context.chapterName(
    title: String,
    number: Double?,
): String {
    if (number == null || number < 0) return title

    val name = NumberFormat.getNumberInstance(Locale.ROOT).apply { isGroupingUsed = false }.format(number)

    return if (title.namesNumber(name)) title else getString(R.string.library_update_chapter_number_title, name, title)
}
