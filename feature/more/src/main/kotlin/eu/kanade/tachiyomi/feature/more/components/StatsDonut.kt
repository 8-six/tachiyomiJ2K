package eu.kanade.tachiyomi.feature.more.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.data.stats.StatsStat
import eu.kanade.tachiyomi.core.designsystem.theme.StatsChartColors
import eu.kanade.tachiyomi.feature.more.R
import eu.kanade.tachiyomi.feature.more.state.StatsSlice

private const val FULL_CIRCLE = 360f
private const val START_ANGLE = -90f
private const val MAIN_RING_STROKE = 0.45f
private const val MAIN_RING_RADIUS = 0.775f
private const val INNER_RING_STROKE = 0.05f
private const val INNER_RING_RADIUS = 0.525f

/** J2K's status donut with its legend; screen readers read the legend, not the drawing. */
@Composable
internal fun StatsDonut(
    slices: StatsSlices,
    modifier: Modifier = Modifier,
    stat: StatsStat? = null,
) {
    if (slices.items.isEmpty()) return

    val palette = statsPalette()
    val colors =
        slices.items.mapIndexed { index, slice ->
            stat?.let { value -> statsSliceColor(stat = value, label = slice.label, index = index) }
                ?: palette[index % palette.size]
        }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(modifier = Modifier.size(140.dp).clearAndSetSemantics {}) {
            drawStatsDonut(values = slices.items.map { slice -> slice.works }, colors = colors)
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            slices.items.forEachIndexed { index, slice ->
                LegendRow(slice = slice, color = colors[index])
            }
        }
    }
}

/** One J2K donut: the slice ring with the hole and the thin pale inner ring of MPAndroidChart's pie. */
internal fun DrawScope.drawStatsDonut(
    values: List<Long>,
    colors: List<Color>,
) {
    val total = values.sum().coerceAtLeast(1L)
    val radius = minOf(a = size.width, b = size.height) / 2f * DONUT_INSET
    val center = Offset(x = size.width / 2f, y = size.height / 2f)
    val mainRadius = radius * MAIN_RING_RADIUS
    val innerRadius = radius * INNER_RING_RADIUS
    var start = START_ANGLE

    values.forEachIndexed { index, value ->
        if (value > 0L) {
            val sweep = FULL_CIRCLE * value.toFloat() / total.toFloat()

            drawSlice(
                color = colors[index % colors.size],
                start = start,
                sweep = sweep,
                rings =
                    DonutRings(
                        center = center,
                        mainRadius = mainRadius,
                        innerRadius = innerRadius,
                        radius = radius,
                    ),
            )
            start += sweep
        }
    }
}

private data class DonutRings(
    val center: Offset,
    val mainRadius: Float,
    val innerRadius: Float,
    val radius: Float,
)

private fun DrawScope.drawSlice(
    color: Color,
    start: Float,
    sweep: Float,
    rings: DonutRings,
) {
    drawArc(
        color = color,
        startAngle = start,
        sweepAngle = sweep,
        useCenter = false,
        topLeft = Offset(x = rings.center.x - rings.mainRadius, y = rings.center.y - rings.mainRadius),
        size = Size(width = rings.mainRadius * 2, height = rings.mainRadius * 2),
        style = Stroke(width = rings.radius * MAIN_RING_STROKE),
    )
    drawArc(
        color = StatsChartColors.pieInnerRing(color),
        startAngle = start,
        sweepAngle = sweep,
        useCenter = false,
        topLeft = Offset(x = rings.center.x - rings.innerRadius, y = rings.center.y - rings.innerRadius),
        size = Size(width = rings.innerRadius * 2, height = rings.innerRadius * 2),
        style = Stroke(width = rings.radius * INNER_RING_STROKE),
    )
}

@Composable
private fun LegendRow(
    slice: StatsSlice,
    color: Color,
) {
    val label = slice.label.text()
    val description = stringResource(R.string.stats_slice_description, label, slice.works.toInt())

    Row(
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(18.dp).clip(CircleShape).background(color))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(text = slice.works.toString(), style = MaterialTheme.typography.bodyMedium)
    }
}

private const val DONUT_INSET = 0.98f
