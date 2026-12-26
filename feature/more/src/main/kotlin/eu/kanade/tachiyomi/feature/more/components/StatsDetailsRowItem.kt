package eu.kanade.tachiyomi.feature.more.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.data.stats.StatsStat
import eu.kanade.tachiyomi.core.designsystem.theme.StatsChartColors
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiCard
import eu.kanade.tachiyomi.feature.more.R
import eu.kanade.tachiyomi.feature.more.state.StatsDetailsRow
import eu.kanade.tachiyomi.feature.more.state.StatsLabel
import kotlin.math.roundToLong

/**
 * One group as J2K's card: colored label in caps, mean score with a star, then Count, Read chapters and Read duration
 * columns. The read duration lists one work: rank, title with its source and the time read.
 */
@Composable
internal fun StatsDetailsRowItem(
    row: StatsDetailsRow,
    stat: StatsStat,
    style: StatsRowStyle,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val label = row.label.text()
    val rank = rankText(stat = stat, index = style.index)
    val zero = stringResource(R.string.stats_percent_zero)
    val countPercentage = percentText(value = row.count, total = style.totalCount) ?: zero
    val chaptersPercentage = percentText(value = row.chaptersRead, total = style.totalChaptersRead) ?: zero
    val duration =
        if (row.readDuration > 0L) durationText(row.readDuration) else stringResource(R.string.stats_none)
    val description = rowDescription(row = row, rank = rank, stat = stat, duration = duration, count = countPercentage)
    val cardShape = MaterialTheme.shapes.medium

    TachiCard(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = scaled(16.dp), vertical = scaled(4.dp))
                .then(if (onClick == null) Modifier else Modifier.clickable(onClick = onClick))
                .defaultMinSize(minHeight = TachiTokens.TouchTarget)
                .clearAndSetSemantics { contentDescription = description },
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant),
    ) {
        if (style.isByDuration) {
            DurationRowContent(
                label = label,
                rank = rank,
                sublabel = row.sublabel,
                duration = duration,
                color = style.color,
            )
        } else {
            GroupCardContent(
                row = row,
                stat = stat,
                label = label,
                rank = rank,
                color = style.color,
                shares = GroupShares(count = countPercentage, chapters = chaptersPercentage, duration = duration),
            )
        }
    }
}

/** The group's share of the count and of the chapters read, and its read duration, as shown in the card. */
private data class GroupShares(
    val count: String,
    val chapters: String,
    val duration: String,
)

@Composable
private fun GroupCardHeader(
    row: StatsDetailsRow,
    stat: StatsStat,
    label: String,
    rank: String?,
    color: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(scaled(8.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        rank?.let { value -> RankBadge(rank = value) }

        val displayLabel = if (stat == StatsStat.SCORE && row.label is StatsLabel.Named) "$label★" else label

        Text(
            text = displayLabel.uppercase(LocalLocale.current.platformLocale),
            style = MaterialTheme.typography.labelLarge,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )

        val score = row.meanScore

        if (score != null && stat != StatsStat.SCORE) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = scoreText(score), style = MaterialTheme.typography.titleMedium)
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = stringResource(R.string.stats_mean_tracking_score),
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Suppress("LongParameterList") // The card shows one group: its row, stat, label, rank, color and shares.
@Composable
private fun GroupCardContent(
    row: StatsDetailsRow,
    stat: StatsStat,
    label: String,
    rank: String?,
    color: Color,
    shares: GroupShares,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = scaled(16.dp), vertical = scaled(14.dp)),
        verticalArrangement = Arrangement.spacedBy(scaled(12.dp)),
    ) {
        GroupCardHeader(row = row, stat = stat, label = label, rank = rank, color = color)

        Row(modifier = Modifier.fillMaxWidth()) {
            MetricColumn(
                title = stringResource(R.string.stats_count),
                value = boldValue(row.count.toString()),
                percentage = shares.count,
                modifier = Modifier.weight(1f),
            )

            MetricColumn(
                title = stringResource(R.string.stats_chapters_read),
                value = chaptersReadText(chaptersRead = row.chaptersRead, totalChapters = row.totalChapters),
                percentage = shares.chapters,
                modifier = Modifier.weight(2f),
            )
            MetricColumn(
                title = stringResource(R.string.stats_read_duration),
                value = AnnotatedString(shares.duration),
                percentage = null,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MetricColumn(
    title: String,
    value: AnnotatedString,
    percentage: String?,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
        )

        if (percentage != null) {
            Text(text = percentage, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun DurationRowContent(
    label: String,
    rank: String?,
    sublabel: String?,
    duration: String,
    color: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = scaled(16.dp), vertical = scaled(14.dp)),
        horizontalArrangement = Arrangement.spacedBy(scaled(8.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        rank?.let { value -> RankBadge(rank = value) }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label.uppercase(LocalLocale.current.platformLocale),
                style = MaterialTheme.typography.labelLarge,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (!sublabel.isNullOrBlank()) {
                Text(
                    text = sublabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Text(text = duration, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun RankBadge(rank: String) {
    Box(
        modifier = Modifier.size(28.dp).clip(CircleShape).background(StatsChartColors.rankBadge),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = rank,
            style = MaterialTheme.typography.labelMedium,
            color = StatsChartColors.onRankBadge,
        )
    }
}

@Composable
@ReadOnlyComposable
private fun rowDescription(
    row: StatsDetailsRow,
    rank: String?,
    stat: StatsStat,
    duration: String,
    count: String,
): String {
    val label = row.label.text()
    val displayLabel = if (stat == StatsStat.SCORE && row.label is StatsLabel.Named) "$label★" else label

    if (stat == StatsStat.READ_DURATION) {
        val chapters =
            pluralStringResource(id = R.plurals.stats_period_chapters, count = row.count, row.count)
        val source = row.sublabel?.takeIf { value -> value.isNotBlank() }

        val place = source?.let { name -> "$name · $chapters" } ?: chapters

        return listOfNotNull(rank, displayLabel, duration, place).joinToString(separator = ", ")
    }

    val score = row.meanScore?.let { value -> stringResource(R.string.stats_mean_score, scoreText(value)) }
    val chapters =
        pluralStringResource(
            id = R.plurals.stats_chapters_progress,
            count = row.totalChapters,
            row.chaptersRead,
            row.totalChapters,
        ).takeIf { row.totalChapters > 0 }

    val head = listOfNotNull(rank, displayLabel, "${row.count} $count", score).joinToString(separator = ", ")
    val tail = listOfNotNull(chapters, duration.takeIf { row.readDuration > 0L })

    return (listOf(head) + tail).joinToString(separator = " · ")
}

@Composable
private fun rankText(
    stat: StatsStat,
    index: Int,
): String? {
    if (stat !in RANKED_STATS) return null

    return String.format(LocalConfiguration.current.locales[0], "%02d.", index + 1)
}

// J2K's StatsDetailsAdapter bolds the count and the chapters read figure; the chapter total and the duration are
// regular. The bold spans live here because this is what the card shows, not a heading of the theme.
private fun boldValue(text: String): AnnotatedString =
    buildAnnotatedString {
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(text) }
    }

private fun chaptersReadText(
    chaptersRead: Int,
    totalChapters: Int,
): AnnotatedString =
    buildAnnotatedString {
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(chaptersRead.toString()) }

        if (totalChapters != 0) append(" / $totalChapters")
    }

// J2K's share in parentheses, without decimals when whole; null when there is nothing to share.
private fun percentText(
    value: Int,
    total: Int,
): String? {
    if (total <= 0 || value <= 0) return null

    // Whole percentages print plainly (100%), the rest with one decimal (70.6%).
    val tenths = (value * PERCENT_TENTHS / total).roundToLong()
    val text = if (tenths % TENTHS == 0L) (tenths / TENTHS).toString() else "${tenths / TENTHS}.${tenths % TENTHS}"

    return "($text%)"
}

private val RANKED_STATS = setOf(StatsStat.TAG, StatsStat.SOURCE, StatsStat.READ_DURATION)
private const val PERCENT_TENTHS = 1000.0
private const val TENTHS = 10L
