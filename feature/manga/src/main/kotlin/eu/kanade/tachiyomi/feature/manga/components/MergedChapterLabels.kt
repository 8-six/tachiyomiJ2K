package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.MergeSourceColors
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.MergedChapterRun

private val DotSize = 12.dp

/** The mark that ties a source to its part of the strip. */
@Composable
internal fun SourceDot(
    colorIndex: Int,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .size(DotSize)
                .background(color = MergeSourceColors.forIndex(colorIndex), shape = CircleShape),
    )
}

/** The chapters of [run], "1 to 20", or its only one. */
@Composable
@ReadOnlyComposable
internal fun rangeText(run: MergedChapterRun): String =
    if (run.first == run.last) {
        chapterNumber(run.first)
    } else {
        stringResource(R.string.entry_merged_range, chapterNumber(run.first), chapterNumber(run.last))
    }

internal fun chapterNumber(number: Double): String =
    if (number % 1.0 == 0.0) number.toLong().toString() else number.toString()
