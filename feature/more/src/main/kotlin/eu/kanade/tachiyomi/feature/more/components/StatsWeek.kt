package eu.kanade.tachiyomi.feature.more.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.feature.more.R
import java.time.format.TextStyle

private val BaseHeight = 4.dp

/** Chapters read per day over the last week, as vertical bars with the weekday under each. */
@Composable
internal fun StatsWeek(
    days: StatsDays,
    modifier: Modifier = Modifier,
) {
    val largest = days.items.maxOfOrNull { day -> day.chapters }?.coerceAtLeast(1) ?: 1
    val bar = MaterialTheme.colorScheme.primary
    val locale = LocalConfiguration.current.locales[0]
    val track = MaterialTheme.colorScheme.surfaceContainerHighest

    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(scaled(8.dp))) {
        days.items.forEach { day ->
            val weekday = day.day.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
            val description = stringResource(R.string.stats_slice_description, weekday, day.chapters)

            Column(
                modifier = Modifier.weight(1f).clearAndSetSemantics { contentDescription = description },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(text = day.chapters.toString(), style = MaterialTheme.typography.labelMedium)
                Canvas(modifier = Modifier.fillMaxWidth().height(96.dp)) {
                    val radius = CornerRadius(x = 4.dp.toPx(), y = 4.dp.toPx())
                    val height = size.height * day.chapters / largest

                    // Only a line to stand on: a full track reads as a full day.
                    drawRoundRect(
                        color = track,
                        topLeft = Offset(x = 0f, y = size.height - BaseHeight.toPx()),
                        size = Size(width = size.width, height = BaseHeight.toPx()),
                        cornerRadius = radius,
                    )
                    drawRoundRect(
                        color = bar,
                        topLeft = Offset(x = 0f, y = size.height - height),
                        size = Size(width = size.width, height = height),
                        cornerRadius = radius,
                    )
                }

                Text(text = weekday, style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
        }
    }
}
