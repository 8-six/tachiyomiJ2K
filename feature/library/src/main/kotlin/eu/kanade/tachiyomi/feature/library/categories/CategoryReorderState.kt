package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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

    private var start by mutableIntStateOf(0)
    private var travelled by mutableFloatStateOf(0f)

    /** How far the dragged row sits from its laid-out place. */
    val offset: Float
        get() {
            val current = listState.layoutInfo.visibleItemsInfo.firstOrNull { item -> item.key == draggedId }

            return current?.let { item -> start + travelled - item.offset } ?: 0f
        }

    fun start(id: Long) {
        draggedId = id
        val rows = listState.layoutInfo.visibleItemsInfo

        start = rows.firstOrNull { item -> item.key == id }?.offset ?: 0
        travelled = 0f
    }

    /** Moves the dragged row by [delta]; [onMove] trades it with the row it now covers. */
    fun drag(
        delta: Float,
        onMove: (from: Long, to: Long) -> Unit,
    ) {
        val visible = listState.layoutInfo.visibleItemsInfo
        val current = visible.firstOrNull { item -> item.key == draggedId } ?: return

        travelled += delta
        val middle = start + travelled + current.size / 2f
        val target =
            visible.firstOrNull { item ->
                item.key is Long &&
                    item.key != current.key &&
                    middle in item.offset.toFloat()..(item.offset + item.size).toFloat()
            }

        if (target != null) onMove(current.key as Long, target.key as Long)
    }

    fun end() {
        draggedId = null
        travelled = 0f
    }
}
