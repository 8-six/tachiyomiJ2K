package eu.kanade.tachiyomi.feature.reader.shared.components

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import kotlin.math.roundToInt

private const val PROGRESS_SHARE = 0.6f

/**
 * J2K's bottom chrome: the [progress] row, when there is one, over the row of [shortcuts]. On a phone on its side both
 * share one line, so the page keeps its height.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReaderBottomBar(
    progress: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    shortcuts: @Composable () -> Unit,
) {
    val spacing = LocalTachiSpacing.current.small
    val window = readerWindowSize()
    val isOneLine = window.isShort && window.isWide
    // The bar's room is kept while the system bars are hidden, so it does not move as they come and go.
    val room =
        WindowInsets.navigationBarsIgnoringVisibility
            .union(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)

    Surface(modifier = modifier, color = MaterialTheme.colorScheme.surfaceContainer) {
        Layout(
            content = {
                progress?.invoke()
                shortcuts()
            },
            modifier = Modifier.windowInsetsPadding(room).padding(spacing),
        ) { rows, constraints ->
            val gap = spacing.roundToPx()

            if (isOneLine && rows.size > 1) {
                val first = ((constraints.maxWidth - gap) * PROGRESS_SHARE).roundToInt()
                val widths = listOf(first, constraints.maxWidth - gap - first)
                val placed = rows.zip(widths) { row, width -> row.measure(Constraints.fixedWidth(width)) }
                val height = placed.maxOf { row -> row.height }

                layout(width = constraints.maxWidth, height = height) {
                    placed.forEachIndexed { index, row ->
                        row.placeRelative(x = index * (first + gap), y = (height - row.height) / 2)
                    }
                }
            } else {
                val placed = rows.map { row -> row.measure(Constraints.fixedWidth(constraints.maxWidth)) }

                layout(
                    width = constraints.maxWidth,
                    height = placed.sumOf { row -> row.height } + gap * (placed.size - 1),
                ) {
                    var top = 0

                    for (row in placed) {
                        row.placeRelative(x = 0, y = top)
                        top += row.height + gap
                    }
                }
            }
        }
    }
}
