package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.round
import androidx.compose.ui.unit.toOffset
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.library.state.LibraryEntryItem
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent

/**
 * The J2K long press drag that reorders entries inside a category. The dragged entry follows the
 * finger while the others take their new places, and the order stays on screen until the library
 * brings the saved one.
 */
@Stable
internal class LibraryReorderState(
    private val scroller: LibraryScroller,
) {
    private data class Drag(
        val itemKey: Any,
        val target: LibraryDragTarget,
        val startPointer: Offset,
        val startTopLeft: Offset,
    )

    // The order a drag left on screen, kept until the section's entries change.
    private data class Preview(
        val base: List<LibraryEntryItem>,
        val order: List<WorkKey>,
    )

    var targets: Map<Any, LibraryDragTarget> = emptyMap()

    private var drag by mutableStateOf<Drag?>(null)
    private var preview by mutableStateOf<Preview?>(null)
    private var pointer by mutableStateOf(Offset.Zero)

    val isDragging: Boolean
        get() = drag != null

    fun isDragged(itemKey: Any): Boolean = drag?.itemKey == itemKey

    fun entriesOf(entries: List<LibraryEntryItem>): List<LibraryEntryItem> {
        val shown = preview?.takeIf { current -> current.base === entries } ?: return entries
        val byKey = entries.associateBy { entry -> entry.key }

        return shown.order.mapNotNull(byKey::get)
    }

    fun start(position: Offset): Boolean {
        val item = scroller.visibleItems.firstOrNull { visible -> visible.bounds.contains(position.round()) }
        val target = item?.let { visible -> targets[visible.key] } ?: return false
        val entries = target.section.entries

        preview = Preview(base = entries, order = entriesOf(entries).map { entry -> entry.key })
        drag =
            Drag(
                itemKey = item.key,
                target = target,
                startPointer = position,
                startTopLeft = item.bounds.topLeft.toOffset(),
            )
        pointer = position

        return true
    }

    fun move(position: Offset) {
        val current = drag ?: return

        pointer = position

        val hovered =
            scroller.visibleItems
                .asSequence()
                .filter { visible -> visible.key != current.itemKey && visible.bounds.contains(position.round()) }
                .mapNotNull { visible -> targets[visible.key] }
                .firstOrNull { target -> target.section.sectionId == current.target.section.sectionId }

        preview?.let { shown -> if (hovered != null) preview = shown.moving(current.target.key, before = hovered.key) }
    }

    // Takes the dragged key out and puts it where the hovered one was, so it passes that entry.
    private fun Preview.moving(
        key: WorkKey,
        before: WorkKey,
    ): Preview {
        val to = order.indexOf(before)
        val moved = order.toMutableList()

        moved.remove(key)
        moved.add(index = to, element = key)

        return copy(order = moved)
    }

    /** Moves the drag again where the finger already is, after the grid scrolled under it. */
    fun follow() = move(pointer)

    fun drop(): LibraryEvent? {
        val current = drag ?: return null
        val order = preview?.order.orEmpty()
        val section = current.target.section

        drag = null

        return LibraryEvent
            .CategoryRearranged(categoryId = section.categoryId, keys = order)
            .takeIf { order != section.entries.map { entry -> entry.key } }
    }

    fun cancel() {
        drag = null
        preview = null
    }

    fun translation(itemKey: Any): Offset {
        val current = drag?.takeIf { dragged -> dragged.itemKey == itemKey } ?: return Offset.Zero
        val moved = pointer - current.startPointer
        val bounds = scroller.visibleItems.firstOrNull { visible -> visible.key == itemKey }?.bounds

        return if (bounds == null) moved else current.startTopLeft + moved - bounds.topLeft.toOffset()
    }

    /** Pixels to scroll this frame: negative near the top edge, positive near the bottom one. */
    fun scrollSpeed(
        edge: Float,
        maxSpeed: Float,
    ): Float {
        if (drag == null) return 0f

        val y = pointer.y
        val bottom = scroller.viewportHeight - edge

        return when {
            y < edge -> -maxSpeed * ((edge - y) / edge).coerceIn(minimumValue = 0f, maximumValue = 1f)
            y > bottom -> maxSpeed * ((y - bottom) / edge).coerceIn(minimumValue = 0f, maximumValue = 1f)
            else -> 0f
        }
    }
}

@Composable
internal fun rememberLibraryReorderState(scroller: LibraryScroller): LibraryReorderState =
    remember(scroller) { LibraryReorderState(scroller) }
