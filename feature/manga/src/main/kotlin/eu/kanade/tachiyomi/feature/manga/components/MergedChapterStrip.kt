package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.MergeSourceColors
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.MergedSourceRow
import eu.kanade.tachiyomi.feature.manga.state.MergedSourcesUiState

// Past this many parts they are too thin for a name or a gap.
private const val MAX_NAMED_RUNS = 24

private val StripHeight = 28.dp
private val RunGap = 2.dp

/** Which source each chapter of the merge comes from: a strip of the chapters in order over its legend. */
@Composable
internal fun MergedChapterStrip(
    state: MergedSourcesUiState,
    modifier: Modifier = Modifier,
) {
    val runs = state.runs

    Column(
        modifier = modifier.fillMaxWidth().padding(scaled(16.dp)),
        verticalArrangement = Arrangement.spacedBy(scaled(10.dp)),
    ) {
        Text(
            text = stringResource(R.string.entry_merged_chapters_title),
            style = MaterialTheme.typography.bodyLarge,
        )

        when {
            runs.size > MAX_NAMED_RUNS -> DrawnStrip(state = state)
            runs.isNotEmpty() -> NamedStrip(state = state)
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(scaled(16.dp)),
            verticalArrangement = Arrangement.spacedBy(scaled(4.dp)),
        ) {
            state.rows.forEach { row -> LegendEntry(row = row) }
        }
    }
}

// The rows under it say the same, so a screen reader skips the strip.
@Composable
private fun NamedStrip(state: MergedSourcesUiState) {
    val colors = state.rows.associate { row -> row.key to MergeSourceColors.forIndex(row.colorIndex) }

    Row(
        horizontalArrangement = Arrangement.spacedBy(RunGap),
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
    ) {
        state.runs.forEach { run ->
            RunLabel(
                label = rangeText(run),
                shortLabel = stringResource(R.string.entry_merged_range_short, chapterNumber(run.first)),
                modifier =
                    Modifier
                        .weight(run.count.toFloat())
                        .height(scaled(StripHeight))
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(colors.getValue(run.key)),
            )
        }
    }
}

@Composable
private fun DrawnStrip(state: MergedSourcesUiState) {
    val runs = state.runs
    val colors = state.rows.associate { row -> row.key to MergeSourceColors.forIndex(row.colorIndex) }

    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(scaled(StripHeight))
                .clip(MaterialTheme.shapes.extraSmall)
                .drawBehind {
                    val chapterWidth = size.width / runs.sumOf { run -> run.count }
                    var x = 0f

                    for (run in runs) {
                        val width = chapterWidth * run.count

                        drawRect(
                            color = colors.getValue(run.key),
                            topLeft = Offset(x = x, y = 0f),
                            size = Size(width = width, height = size.height),
                        )
                        x += width
                    }
                },
    )
}

// The whole range where it fits, else where it starts, else nothing.
@Composable
private fun RunLabel(
    label: String,
    shortLabel: String,
    modifier: Modifier = Modifier,
) {
    Layout(
        content = {
            RunText(label)
            RunText(shortLabel)
        },
        modifier = modifier,
    ) { measurables, constraints ->
        val fitting =
            measurables
                .map { measurable -> measurable.measure(Constraints()) }
                .firstOrNull { text -> text.width <= constraints.maxWidth && text.height <= constraints.maxHeight }

        layout(width = constraints.maxWidth, height = constraints.maxHeight) {
            fitting?.place(
                x = (constraints.maxWidth - fitting.width) / 2,
                y = (constraints.maxHeight - fitting.height) / 2,
            )
        }
    }
}

@Composable
private fun RunText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MergeSourceColors.onSource,
        maxLines = 1,
        modifier = Modifier.padding(horizontal = 2.dp),
    )
}

@Composable
private fun LegendEntry(row: MergedSourceRow) {
    val count = pluralStringResource(id = R.plurals.entry_chapter_count, count = row.usedCount, row.usedCount)
    val description = "${row.sourceName}: $count"

    Row(
        horizontalArrangement = Arrangement.spacedBy(scaled(6.dp)),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.clearAndSetSemantics { contentDescription = description },
    ) {
        SourceDot(colorIndex = row.colorIndex)
        Text(
            text = "${row.sourceName} ${row.usedCount}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
