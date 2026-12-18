package eu.kanade.tachiyomi.feature.more.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.feature.more.R
import eu.kanade.tachiyomi.feature.more.state.StatsSlice

private const val FULL_CIRCLE = 360f
private const val START_ANGLE = -90f

/** J2K's status pie as a donut with a legend; screen readers read the legend, not the drawing. */
@Composable
internal fun StatsDonut(
    slices: StatsSlices,
    modifier: Modifier = Modifier,
) {
    val palette = statsPalette()
    val total = slices.items.sumOf { slice -> slice.works }.coerceAtLeast(1L)
    val track = MaterialTheme.colorScheme.surfaceContainerHighest

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(modifier = Modifier.size(120.dp).clearAndSetSemantics {}) {
            val stroke = Stroke(width = 24.dp.toPx())
            // Arcs are stroked on their bounds, so inset them by half the stroke to stay inside the canvas.
            val inset = Offset(x = stroke.width / 2, y = stroke.width / 2)
            val arcSize = Size(width = size.width - stroke.width, height = size.height - stroke.width)
            var start = START_ANGLE

            drawArc(
                color = track,
                startAngle = 0f,
                sweepAngle = FULL_CIRCLE,
                useCenter = false,
                topLeft = inset,
                size = arcSize,
                style = stroke,
            )
            slices.items.forEachIndexed { index, slice ->
                val sweep = FULL_CIRCLE * slice.works / total

                drawArc(
                    color = palette[index % palette.size],
                    startAngle = start,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = inset,
                    size = arcSize,
                    style = stroke,
                )
                start += sweep
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            slices.items.forEachIndexed { index, slice ->
                LegendRow(slice = slice, color = palette[index % palette.size])
            }
        }
    }
}

@Composable
private fun LegendRow(
    slice: StatsSlice,
    color: Color,
) {
    val label = slice.label.text()
    val description = stringResource(R.string.stats_slice_description, label, slice.works.toInt())

    Row(
        modifier = Modifier.clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(color))
        Text(text = "$label (${slice.works})", style = MaterialTheme.typography.bodyMedium)
    }
}
