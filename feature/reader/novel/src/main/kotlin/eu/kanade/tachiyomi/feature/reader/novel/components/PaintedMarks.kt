package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextLayoutResult

/** Mark outlines built from a layout, with their colors, ready to draw. */
internal class PaintedMarks private constructor(
    private val paths: List<Path>,
    private val colors: List<Color>,
) {
    // An indexed loop: the draw pass runs on every frame of a page turn and must not allocate an iterator.
    fun DrawScope.paint() {
        for (index in paths.indices) drawPath(path = paths[index], color = colors[index])
    }

    companion object {
        /** [marks] outlined on [layout] line by line, in their drawing order. */
        fun outline(
            layout: TextLayoutResult?,
            marks: NovelMarks,
        ): PaintedMarks {
            val length = layout?.run { layoutInput.text.length } ?: 0
            val shown = marks.marks.filter { mark -> mark.end <= length }

            return PaintedMarks(
                paths = shown.mapNotNull { mark -> layout?.getPathForRange(start = mark.start, end = mark.end) },
                colors = shown.map { mark -> marks.colors.colorOf(mark) },
            )
        }
    }
}

/**
 * Paints [marks] behind the text of the layout [layout] returns. The outlines are built when the marks or the layout
 * change, not on every frame, and a change of marks never lays the text out again.
 */
internal fun Modifier.textMarks(
    layout: () -> TextLayoutResult?,
    marks: NovelMarks,
): Modifier =
    drawWithCache {
        val painted = PaintedMarks.outline(layout = layout(), marks = marks)

        onDrawBehind { with(painted) { paint() } }
    }
