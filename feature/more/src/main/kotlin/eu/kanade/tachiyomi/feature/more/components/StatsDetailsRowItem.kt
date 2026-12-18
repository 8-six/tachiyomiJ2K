package eu.kanade.tachiyomi.feature.more.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.data.stats.StatsStat
import eu.kanade.tachiyomi.feature.more.R
import eu.kanade.tachiyomi.feature.more.state.StatsDetailsRow
import eu.kanade.tachiyomi.feature.more.state.StatsLabel

/**
 * One group as J2K lists it under its chart: rank, name and series count with its share, then mean score, chapters
 * read, time read and the source on a read duration row, over a bar scaled to [StatsRowStyle.largest].
 */
@Composable
internal fun StatsDetailsRowItem(
    row: StatsDetailsRow,
    stat: StatsStat,
    style: StatsRowStyle,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val label =
        row.label.text().let { text ->
            if (stat == StatsStat.SCORE && row.label is StatsLabel.Named) "$text★" else text
        }

    val rank = rankText(stat = stat, index = style.index)
    val value =
        if (style.isByDuration) {
            durationText(row.readDuration)
        } else {
            countText(
                row = row,
                total = style.totalCount,
            )
        }

    val details = rowDetails(row = row, isByDuration = style.isByDuration)
    val description = listOfNotNull(rank, label, value, details).filter(String::isNotEmpty).joinToString(", ")
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val amount = if (style.isByDuration) row.readDuration else row.count.toLong()

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .then(if (onClick == null) Modifier else Modifier.clickable(onClick = onClick))
                .defaultMinSize(minHeight = 48.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clearAndSetSemantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        RowHeader(rank = rank, label = label, value = value)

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
                color = style.color,
                size = Size(width = size.width * amount / style.largest.coerceAtLeast(1L), height = size.height),
                cornerRadius = radius,
            )
        }
    }
}

@Composable
private fun RowHeader(
    rank: String?,
    label: String,
    value: String,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (rank != null) {
            Text(text = rank, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }

        Text(text = label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(text = value, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
@ReadOnlyComposable
private fun rankText(
    stat: StatsStat,
    index: Int,
): String? {
    if (stat !in RANKED_STATS) return null

    return String.format(LocalConfiguration.current.locales[0], "%02d.", index + 1)
}

@Composable
@ReadOnlyComposable
private fun countText(
    row: StatsDetailsRow,
    total: Int,
): String {
    val locale = LocalConfiguration.current.locales[0]
    val percentage = String.format(locale, "%.1f", row.count * 100.0 / total.coerceAtLeast(1))

    return "${row.count} ($percentage%)"
}

@Composable
@ReadOnlyComposable
private fun rowDetails(
    row: StatsDetailsRow,
    isByDuration: Boolean,
): String {
    val parts =
        if (isByDuration) {
            listOfNotNull(
                row.sublabel?.takeIf { label -> label.isNotBlank() },
                pluralStringResource(id = R.plurals.stats_period_chapters, count = row.count, row.count),
            )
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

private val RANKED_STATS = setOf(StatsStat.TAG, StatsStat.SOURCE, StatsStat.READ_DURATION)
