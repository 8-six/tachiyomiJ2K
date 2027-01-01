package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.round
import androidx.compose.ui.unit.toOffset
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.LocalBottomBarPadding
import eu.kanade.tachiyomi.feature.library.state.LibraryEntryItem
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent

/**
 * The J2K long press drag that reorders entries inside a category, or carries one into another
 * category. The dragged entry follows the finger while the others take their new places, and the
 * order stays on screen until the library brings the saved one.
 */
@Stable
internal class LibraryReorderState(
    private val scroller: LibraryScroller,
) {
    private data class Drag(
        val item: LibraryEntryItem,
        val origin: LibraryDragTarget.Section,
        val section: LibraryDragTarget.Section,
        val startPointer: Offset,
        val startTopLeft: Offset,
    ) {
        val itemKey: String
            get() = section.itemKey(item.key)
    }

    // The order a drag left on a section, kept until that section's entries change.
    private class Preview(
        val base: List<LibraryEntryItem>,
        val order: List<LibraryEntryItem>,
    ) {
        fun without(item: LibraryEntryItem): Preview =
            Preview(base = base, order = order.filterNot { entry -> entry.key == item.key })

        // Takes the dragged entry out and puts it where the hovered one was, so it passes that entry; an entry
        // from another section lands before the hovered one.
        fun placing(
            item: LibraryEntryItem,
            before: LibraryEntryItem,
        ): Preview {
            val to = order.indexOfFirst { entry -> entry.key == before.key }
            val moved = order.filterNot { entry -> entry.key == item.key }.toMutableList()

            moved.add(index = to.coerceIn(minimumValue = 0, maximumValue = moved.size), element = item)

            return Preview(base = base, order = moved)
        }
    }

    var targets: Map<Any, LibraryDragTarget> = emptyMap()

    /** Set from the grid: a long press while entries are picked extends the pick and starts no drag. */
    var isSelecting: Boolean = false

    /** A finger is down on the grid. A long press without one comes from a screen reader and drags nothing. */
    var isPressed: Boolean = false

    private var drag by mutableStateOf<Drag?>(null)
    private var previews by mutableStateOf<Map<String, Preview>>(emptyMap())
    private var previewsBefore: Map<String, Preview> = emptyMap()
    private var pointer by mutableStateOf(Offset.Zero)

    /** Height of the grid's bottom that the navigation bar lies over; the edge to scroll at sits above it. */
    var coveredHeight = 0f

    val isDragging: Boolean
        get() = drag != null

    /** The work being dragged. */
    val draggedKey: WorkKey?
        get() = drag?.run { item.key }

    fun isDragged(itemKey: Any): Boolean = drag?.itemKey == itemKey

    fun entriesOf(
        sectionId: String,
        entries: List<LibraryEntryItem>,
    ): List<LibraryEntryItem> = previews[sectionId]?.takeIf { shown -> shown.base === entries }?.order ?: entries

    fun start(position: Offset): Boolean {
        val item = scroller.visibleItems.firstOrNull { visible -> visible.bounds.contains(position.round()) }
        val target = item?.let { visible -> targets[visible.key] } ?: return false

        previewsBefore = previews
        drag =
            Drag(
                item = target.entry,
                origin = target.section,
                section = target.section,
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
                .firstOrNull { target -> current.canEnter(target.section) }
                ?: return
        val from = current.section
        val to = hovered.section

        if (from.sectionId != to.sectionId) {
            previews = previews + (from.sectionId to preview(from).without(current.item))
            drag = current.copy(section = to)
        }

        previews = previews + (to.sectionId to preview(to).placing(current.item, before = hovered.entry))
    }

    // The same section, the section the drag came from, or one that does not hold the entry yet.
    private fun Drag.canEnter(target: LibraryDragTarget.Section): Boolean =
        target.sectionId == section.sectionId ||
            target.sectionId == origin.sectionId ||
            target.entries.none { entry -> entry.key == item.key }

    private fun preview(section: LibraryDragTarget.Section): Preview =
        Preview(base = section.entries, order = entriesOf(sectionId = section.sectionId, entries = section.entries))

    /** Moves the drag again where the finger already is, after the grid scrolled under it. */
    fun follow() = move(pointer)

    fun drop(): LibraryEvent? {
        val current = drag ?: return null
        val section = current.section
        val origin = current.origin
        val keys = entriesOf(sectionId = section.sectionId, entries = section.entries).map { entry -> entry.key }
        val originKeys = origin.entries.map { entry -> entry.key }

        drag = null

        return when {
            section.sectionId != origin.sectionId -> {
                LibraryEvent.EntryMovedToCategory(
                    key = current.item.key,
                    fromCategoryId = origin.categoryId,
                    toCategoryId = section.categoryId,
                    keys = keys,
                    fromKeys = originKeys,
                )
            }

            keys != originKeys -> {
                LibraryEvent.CategoryRearranged(categoryId = section.categoryId, keys = keys)
            }

            else -> {
                null
            }
        }
    }

    fun cancel() {
        drag = null
        previews = previewsBefore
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
        val bottom = scroller.viewportHeight - coveredHeight - edge

        return when {
            y < edge -> -maxSpeed * ((edge - y) / edge).coerceIn(minimumValue = 0f, maximumValue = 1f)
            y > bottom -> maxSpeed * ((y - bottom) / edge).coerceIn(minimumValue = 0f, maximumValue = 1f)
            else -> 0f
        }
    }
}

@Composable
internal fun rememberLibraryReorderState(scroller: LibraryScroller): LibraryReorderState {
    val state = remember(scroller) { LibraryReorderState(scroller) }
    val covered = with(LocalDensity.current) { LocalBottomBarPadding.current.toPx() }

    SideEffect { state.coveredHeight = covered }

    return state
}
