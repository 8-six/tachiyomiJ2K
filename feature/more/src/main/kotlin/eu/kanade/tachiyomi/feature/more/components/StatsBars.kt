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
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.feature.more.R

/** Horizontal bars, one per slice, scaled to the largest; the tracker list adds its mean score. */
@Composable
internal fun StatsBars(
    slices: StatsSlices,
    modifier: Modifier = Modifier,
) {
    val largest = slices.items.maxOfOrNull { slice -> slice.works }?.coerceAtLeast(1L) ?: 1L
    val palette = statsPalette()
    val locale = LocalConfiguration.current.locales[0]
    val track = MaterialTheme.colorScheme.surfaceContainerHighest

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        slices.items.forEachIndexed { index, slice ->
            val label = slice.label.text()
            val description = stringResource(R.string.stats_slice_description, label, slice.works.toInt())
            val color = palette[index % palette.size]

            Column(modifier = Modifier.clearAndSetSemantics { contentDescription = description }) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text(text = slice.works.toString(), style = MaterialTheme.typography.labelLarge)
                }

                slice.meanScore?.let { score ->
                    Text(
                        text =
                            stringResource(
                                R.string.stats_mean_score,
                                String.format(locale, "%.1f", score),
                            ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Canvas(modifier = Modifier.fillMaxWidth().height(8.dp)) {
                    val radius = CornerRadius(size.height / 2)

                    drawRoundRect(color = track, cornerRadius = radius)
                    drawRoundRect(
                        color = color,
                        size = Size(width = size.width * slice.works / largest, height = size.height),
                        cornerRadius = radius,
                    )
                }
            }
        }
    }
}
