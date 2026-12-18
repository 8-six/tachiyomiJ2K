package eu.kanade.tachiyomi.feature.more.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.data.stats.StatsStat
import eu.kanade.tachiyomi.feature.more.state.StatsChartStyle
import eu.kanade.tachiyomi.feature.more.state.StatsChartValue
import eu.kanade.tachiyomi.feature.more.state.StatsChartValues
import eu.kanade.tachiyomi.feature.more.state.chartStyle

private const val FULL_CIRCLE = 360f
private const val START_ANGLE = -90f

/** J2K's header chart over the detailed statistics rows, drawn on a Canvas from the theme palette. */
@Composable
internal fun StatsDetailsChart(
    stat: StatsStat,
    values: StatsChartValues,
    modifier: Modifier = Modifier,
) {
    if (values.items.isEmpty()) return

    val palette = statsPalette()
    val line = MaterialTheme.colorScheme.primary

    if (palette.isEmpty()) return

    Canvas(modifier = modifier.fillMaxWidth().height(140.dp).clearAndSetSemantics {}) {
        when (stat.chartStyle()) {
            StatsChartStyle.PIE -> drawPie(values = values.items, palette = palette)
            StatsChartStyle.BAR -> drawBars(values = values.items, palette = palette)
            StatsChartStyle.LINE -> drawLine(values = values.items, line = line)
        }
    }
}

private fun DrawScope.drawPie(
    values: List<StatsChartValue>,
    palette: List<Color>,
) {
    val total = values.sumOf { value -> value.value }.coerceAtLeast(1L)
    val radius = minOf(a = size.width, b = size.height) / 2 - 4.dp.toPx()
    val topLeft = Offset(x = (size.width - radius * 2) / 2, y = (size.height - radius * 2) / 2)
    val arcSize = Size(width = radius * 2, height = radius * 2)
    var start = START_ANGLE

    values.forEachIndexed { index, value ->
        val sweep = FULL_CIRCLE * value.value / total

        drawArc(
            color = palette[index % palette.size],
            startAngle = start,
            sweepAngle = sweep,
            useCenter = true,
            topLeft = topLeft,
            size = arcSize,
        )
        start += sweep
    }
}

private fun DrawScope.drawBars(
    values: List<StatsChartValue>,
    palette: List<Color>,
) {
    val largest = values.maxOf { value -> value.value }.coerceAtLeast(1L)
    val gap = 4.dp.toPx()
    val slot = (size.width - gap * (values.size - 1)) / values.size

    values.forEachIndexed { index, value ->
        val barHeight = size.height * value.value / largest
        val left = index * (slot + gap)

        drawRect(
            color = palette[index % palette.size],
            topLeft = Offset(x = left, y = size.height - barHeight),
            size = Size(width = slot, height = barHeight),
        )
    }
}

private fun DrawScope.drawLine(
    values: List<StatsChartValue>,
    line: Color,
) {
    val largest = values.maxOf { value -> value.value }.coerceAtLeast(1L)
    val step = if (values.size > 1) size.width / (values.size - 1) else 0f
    val points =
        values.mapIndexed { index, value ->
            Offset(
                x = if (values.size > 1) index * step else size.width / 2,
                y = size.height - size.height * value.value / largest,
            )
        }

    val path = Path()

    points.forEachIndexed { index, point ->
        if (index == 0) {
            path.moveTo(x = point.x, y = point.y)
        } else {
            path.lineTo(x = point.x, y = point.y)
        }
    }

    drawPath(path = path, color = line, style = Stroke(width = 2.dp.toPx()))

    points.forEach { point -> drawCircle(color = line, radius = 4.dp.toPx(), center = point) }
}
