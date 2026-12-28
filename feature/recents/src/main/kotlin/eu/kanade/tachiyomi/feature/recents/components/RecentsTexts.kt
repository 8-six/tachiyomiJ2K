package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.feature.recents.R
import java.text.DecimalFormat

/** What stands between the parts of a line. */
internal const val PART_SEPARATOR = " • "

/** "Chapters 41 to 43", or how many there are when one of them has no number. */
@Suppress("UnstableCollections") // Read here and not kept.
@Composable
@ReadOnlyComposable
internal fun chaptersLine(numbers: List<Double?>): String {
    val known = numbers.filterNotNull().filter { number -> number >= 0.0 }
    val hasRange = known.size == numbers.size && known.distinct().size > 1

    return if (hasRange) {
        stringResource(R.string.recents_chapters_range, known.min().shown(), known.max().shown())
    } else {
        pluralStringResource(id = R.plurals.recents_chapters_count, count = numbers.size, numbers.size)
    }
}

/** "Chapter 41", or the [title] of a chapter without a number. */
@Composable
@ReadOnlyComposable
internal fun chapterLine(
    title: String,
    number: Double?,
): String =
    if (number == null || number < 0.0) title else stringResource(R.string.recents_chapter_number, number.shown())

private fun Double.shown(): String = DecimalFormat("#.###").format(this)
