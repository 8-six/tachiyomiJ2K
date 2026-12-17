package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * The drag on a category's handle: the row follows the finger and trades places with the row its
 * middle passes over, like J2K's drag handle.
 */
@Stable
internal class CategoryReorderState(
    private val listState: LazyListState,
) {
    var draggedId by mutableStateOf<Long?>(null)
        private set

    /** How far the dragged row sits from its laid-out place. */
    var offset by mutableFloatStateOf(0f)
        private set

    fun start(id: Long) {
        draggedId = id
        offset = 0f
    }

    /** Moves the dragged row by [delta]; [onMove] trades it with the row it now covers. */
    fun drag(
        delta: Float,
        onMove: (from: Long, to: Long) -> Unit,
    ) {
        val visible = listState.layoutInfo.visibleItemsInfo
        val current = visible.firstOrNull { item -> item.key == draggedId } ?: return

        offset += delta
        val middle = current.offset + offset + current.size / 2f
        val target =
            visible.firstOrNull { item ->
                item.key is Long &&
                    item.key != current.key &&
                    middle in item.offset.toFloat()..(item.offset + item.size).toFloat()
            }

        if (target != null) {
            onMove(current.key as Long, target.key as Long)
            // The row is laid out at the target's place next, so keep it under the finger.
            offset += current.offset - target.offset
        }
    }

    fun end() {
        draggedId = null
        offset = 0f
    }
}
