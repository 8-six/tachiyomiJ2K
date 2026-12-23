package eu.kanade.tachiyomi.feature.downloads.screens

import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * The drag on a handle of the queue. The row follows the finger and passes the siblings it covers half of; siblings
 * are the lazy keys it may trade places with, so a chapter stays inside its source as in J2K.
 */
@Stable
internal class DownloadReorderState(
    private val listState: LazyListState,
) {
    var draggedKey by mutableStateOf<String?>(null)
        private set

    private var siblings by mutableStateOf<List<String>>(emptyList())
    private var top by mutableFloatStateOf(0f)
    private var height = 0
    private var siblingsBefore: List<String> = emptyList()

    /** The [items] of the dragged row's group in the order of the drag, any other list as it is. */
    fun <T> arranged(
        items: List<T>,
        key: (T) -> String,
    ): List<T> {
        val dragged = draggedKey

        if (dragged == null || items.none { item -> key(item) == dragged }) return items

        val places = siblings.withIndex().associate { (place, sibling) -> sibling to place }

        return items.sortedBy { item -> places[key(item)] ?: siblings.size }
    }

    fun start(row: DownloadReorderRow) {
        val item = visible(row.key) ?: return

        siblings = row.siblings
        siblingsBefore = row.siblings
        top = item.offset.toFloat()
        height = item.size
        draggedKey = row.key
    }

    /** Moves the dragged row by [delta] pixels; 0 checks its place again after the list scrolled under it. */
    fun drag(delta: Float) {
        val dragged = draggedKey?.let(::visible) ?: return
        val from = siblings.indexOf(dragged.key)

        top += delta

        val passed =
            listState.layoutInfo.visibleItemsInfo
                .filter { item -> isPassed(item = item, dragged = dragged) }
                .map { item -> siblings.indexOf(item.key) }

        val to = passed.maxOrNull()?.takeIf { place -> place > from } ?: passed.minOrNull()

        if (to != null) {
            siblings = siblings.toMutableList().apply { add(to, removeAt(from)) }
        }
    }

    /** Ends the drag; the new order of the siblings, or null when it did not change. */
    fun drop(): List<String>? {
        val order = siblings.takeIf { draggedKey != null && it != siblingsBefore }

        draggedKey = null

        return order
    }

    fun cancel() {
        draggedKey = null
    }

    /** How far the dragged row sits from its laid-out place. */
    fun translation(): Float = draggedKey?.let(::visible)?.let { item -> top - item.offset } ?: 0f

    /** Pixels to scroll this frame: negative near the top edge, positive near the bottom one. */
    fun scrollSpeed(
        edge: Float,
        maxSpeed: Float,
    ): Float {
        if (draggedKey == null) return 0f

        val layout = listState.layoutInfo
        val above = edge - top
        val below = top + height - (layout.viewportEndOffset - layout.afterContentPadding - edge)

        return when {
            above > 0 && listState.canScrollBackward -> -maxSpeed * (above / edge).coerceAtMost(1f)
            below > 0 && listState.canScrollForward -> maxSpeed * (below / edge).coerceAtMost(1f)
            else -> 0f
        }
    }

    // The layout is a frame old right after a trade, so a row counts only where both orders agree.
    private fun isPassed(
        item: LazyListItemInfo,
        dragged: LazyListItemInfo,
    ): Boolean {
        val place = siblings.indexOf(item.key)
        val from = siblings.indexOf(dragged.key)
        val middle = item.offset + item.size / 2f

        return when {
            place < 0 || place == from -> false
            place > from -> item.offset > dragged.offset && top + height > middle
            else -> item.offset < dragged.offset && top < middle
        }
    }

    private fun visible(key: String): LazyListItemInfo? =
        listState.layoutInfo.visibleItemsInfo.firstOrNull { item -> item.key == key }
}
