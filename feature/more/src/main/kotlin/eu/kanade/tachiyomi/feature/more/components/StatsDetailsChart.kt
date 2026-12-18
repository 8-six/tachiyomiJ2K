package eu.kanade.tachiyomi.feature.more.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.tachiyomi.core.data.stats.StatsStat
import eu.kanade.tachiyomi.feature.more.state.StatsChartStyle
import eu.kanade.tachiyomi.feature.more.state.StatsChartValues
import eu.kanade.tachiyomi.feature.more.state.chartStyle

/** J2K's header chart over the detailed statistics rows: a donut, bars or a line from the shared palette. */
@Composable
internal fun StatsDetailsChart(
    stat: StatsStat,
    values: StatsChartValues,
    modifier: Modifier = Modifier,
) {
    if (values.items.isEmpty()) return

    val colors =
        values.items.mapIndexed { index, value ->
            statsSliceColor(stat = stat, label = value.label, index = index)
        }

    val labels = values.items.map { value -> value.label.text() }
    val contentColor = MaterialTheme.colorScheme.onSurface
    val baselineColor = MaterialTheme.colorScheme.outlineVariant
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = TextStyle(fontSize = 10.sp, color = contentColor)
    val shapeModifier =
        when (stat.chartStyle()) {
            StatsChartStyle.PIE -> Modifier.aspectRatio(1f)
            StatsChartStyle.BAR, StatsChartStyle.LINE -> Modifier.height(200.dp)
        }

    Canvas(modifier = modifier.fillMaxWidth().then(shapeModifier).clearAndSetSemantics {}) {
        when (stat.chartStyle()) {
            StatsChartStyle.PIE -> {
                drawStatsDonut(values = values.items.map { value -> value.value }, colors = colors)
            }

            StatsChartStyle.BAR -> {
                drawBars(
                    values = values.items.map { value -> value.value },
                    labels = labels,
                    colors = colors,
                    chartText =
                        ChartText(
                            measurer = textMeasurer,
                            style = labelStyle,
                            color = contentColor,
                            baseline = baselineColor,
                        ),
                    isDuration = stat == StatsStat.READ_DURATION,
                )
            }

            StatsChartStyle.LINE -> {
                drawLine(
                    values = values.items.map { value -> value.value },
                    labels = labels,
                    line = contentColor,
                    chartText =
                        ChartText(
                            measurer = textMeasurer,
                            style = labelStyle,
                            color = contentColor,
                            baseline = baselineColor,
                        ),
                )
            }
        }
    }
}

/** How the chart writes its values and labels: the measurer, the style and the text color. */
private data class ChartText(
    val measurer: TextMeasurer,
    val style: TextStyle,
    val color: Color,
    val baseline: Color,
)

private fun DrawScope.drawCentered(
    text: String,
    centerX: Float,
    top: Float,
    chartText: ChartText,
) {
    val measured = chartText.measurer.measure(text = text, style = chartText.style)
    val x =
        (centerX - measured.size.width / 2f)
            .coerceIn(minimumValue = 0f, maximumValue = size.width - measured.size.width)

    drawText(textLayoutResult = measured, color = chartText.color, topLeft = Offset(x = x, y = top))
}

private fun DrawScope.drawBars(
    values: List<Long>,
    labels: List<String>,
    colors: List<Color>,
    chartText: ChartText,
    isDuration: Boolean,
) {
    val largest = values.maxOf { value -> value }.coerceAtLeast(1L)
    val chartBottom = size.height - 20.dp.toPx()
    val chartHeight = (chartBottom - 18.dp.toPx()).coerceAtLeast(1f)
    val slot = size.width / values.size
    val barWidth = slot * BAR_WIDTH_FRACTION

    drawLine(
        color = chartText.baseline,
        start = Offset(x = 0f, y = chartBottom),
        end = Offset(x = size.width, y = chartBottom),
        strokeWidth = 1.dp.toPx(),
    )

    values.forEachIndexed { index, value ->
        val center = slot * (index + BAR_CENTER)
        val barHeight = chartHeight * value / largest
        val barTop = chartBottom - barHeight

        drawRect(
            color = colors[index % colors.size],
            topLeft = Offset(x = center - barWidth / 2, y = barTop),
            size = Size(width = barWidth, height = barHeight),
        )

        val text = if (isDuration) durationText(value) else value.toString()

        drawCentered(
            text = text,
            centerX = center,
            top = barTop - chartText.lineHeight() - 2.dp.toPx(),
            chartText = chartText,
        )
        drawCentered(
            text = shortLabel(labels.getOrElse(index) { "" }),
            centerX = center,
            top = chartBottom + 4.dp.toPx(),
            chartText = chartText,
        )
    }
}

private fun ChartText.lineHeight(): Float {
    val measured = measurer.measure(text = "0", style = style)

    return measured.size.height.toFloat()
}

private fun DrawScope.drawLine(
    values: List<Long>,
    labels: List<String>,
    line: Color,
    chartText: ChartText,
) {
    val largest = values.maxOf { value -> value }.coerceAtLeast(1L)
    val chartTop = 20.dp.toPx()
    val chartBottom = size.height - 20.dp.toPx()
    val chartHeight = (chartBottom - chartTop).coerceAtLeast(1f)
    val step = if (values.size > 1) size.width / (values.size - 1) else 0f
    val points =
        values.mapIndexed { index, value ->
            Offset(
                x = if (values.size > 1) index * step else size.width / 2,
                y = chartBottom - chartHeight * value / largest,
            )
        }

    drawLineFill(points = points, line = line, top = chartTop, bottom = chartBottom)
    drawPath(path = linePath(points), color = line, style = Stroke(width = 2.dp.toPx()))

    points.forEachIndexed { index, point ->
        drawCircle(color = line, radius = 3.dp.toPx(), center = point)
        drawCentered(
            text = values[index].toString(),
            centerX = point.x,
            top = point.y - chartText.lineHeight() - 4.dp.toPx(),
            chartText = chartText,
        )
        drawCentered(
            text = shortLabel(labels.getOrElse(index) { "" }),
            centerX = point.x,
            top = chartBottom + 4.dp.toPx(),
            chartText = chartText,
        )
    }
}

private fun DrawScope.drawLineFill(
    points: List<Offset>,
    line: Color,
    top: Float,
    bottom: Float,
) {
    if (points.size < 2) return

    val fillPath =
        Path().apply {
            moveTo(x = points.first().x, y = bottom)
            points.forEach { point -> lineTo(x = point.x, y = point.y) }
            lineTo(x = points.last().x, y = bottom)
            close()
        }

    drawPath(
        path = fillPath,
        brush =
            Brush.verticalGradient(
                colors = listOf(line.copy(alpha = FILL_TOP_ALPHA), line.copy(alpha = 0f)),
                startY = top,
                endY = bottom,
            ),
    )
}

private fun linePath(points: List<Offset>): Path =
    Path().apply {
        points.forEachIndexed { index, point ->
            if (index == 0) moveTo(x = point.x, y = point.y) else lineTo(x = point.x, y = point.y)
        }
    }

private fun shortLabel(label: String): String =
    if (label.length > MAX_LABEL_CHARS) "${label.take(MAX_LABEL_CHARS)}…" else label

private const val BAR_WIDTH_FRACTION = 0.6f
private const val BAR_CENTER = 0.5f
private const val FILL_TOP_ALPHA = 0.25f
private const val MAX_LABEL_CHARS = 6
