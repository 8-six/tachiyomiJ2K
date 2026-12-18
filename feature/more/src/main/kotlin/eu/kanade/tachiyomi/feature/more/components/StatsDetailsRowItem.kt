package eu.kanade.tachiyomi.feature.more.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.feature.more.R
import eu.kanade.tachiyomi.feature.more.state.StatsDetailsRow

/**
 * One group as J2K lists it under its chart: name and series count, then mean score, chapters read and time read,
 * over a bar scaled to [largest]. A [isByDuration] row is a title of the week, measured by its time read.
 */
@Composable
internal fun StatsDetailsRowItem(
    row: StatsDetailsRow,
    largest: Long,
    color: Color,
    isByDuration: Boolean,
    modifier: Modifier = Modifier,
) {
    val label = row.label.text()
    val value = if (isByDuration) durationText(row.readDuration) else row.count.toString()
    val details = rowDetails(row = row, isByDuration = isByDuration)
    val description = listOf(label, value, details).filter(String::isNotEmpty).joinToString(separator = ", ")
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val amount = if (isByDuration) row.readDuration else row.count.toLong()

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clearAndSetSemantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(text = value, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }

        if (details.isNotEmpty()) {
            Text(
                text = details,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Canvas(modifier = Modifier.fillMaxWidth().height(8.dp)) {
            val radius = CornerRadius(size.height / 2)

            drawRoundRect(color = track, cornerRadius = radius)
            drawRoundRect(
                color = color,
                size = Size(width = size.width * amount / largest.coerceAtLeast(1L), height = size.height),
                cornerRadius = radius,
            )
        }
    }
}

@Composable
@ReadOnlyComposable
private fun rowDetails(
    row: StatsDetailsRow,
    isByDuration: Boolean,
): String {
    val parts =
        if (isByDuration) {
            listOf(pluralStringResource(id = R.plurals.stats_period_chapters, count = row.count, row.count))
        } else {
            listOfNotNull(
                row.meanScore?.let { score -> stringResource(R.string.stats_mean_score, scoreText(score)) },
                pluralStringResource(
                    id = R.plurals.stats_chapters_progress,
                    count = row.totalChapters,
                    row.chaptersRead,
                    row.totalChapters,
                ).takeIf { row.totalChapters > 0 },
                durationText(row.readDuration).takeIf { row.readDuration > 0L },
            )
        }

    return parts.joinToString(separator = " · ")
}
