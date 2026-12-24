package eu.kanade.tachiyomi.feature.library.components

import eu.kanade.tachiyomi.feature.library.state.LibraryCategorySwitcher
import eu.kanade.tachiyomi.feature.library.state.LibraryDisplaySettings
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent

/** J2K with one category shown: the list swiped towards the start brings the next category in. */
internal fun LibraryCategorySwitcher.swipeAction(onEvent: (LibraryEvent) -> Unit): (Int) -> Unit =
    { step ->
        choices.getOrNull(current - step)?.let { choice -> onEvent(LibraryEvent.CategorySelected(choice.id)) }
    }

/**
 * J2K moves the category selector by dragging it: one place from [shownAt] towards the side it was dragged to. The
 * first drag also ends J2K's tip, even against the edge.
 */
internal fun LibraryDisplaySettings.moveSelectorAction(
    shownAt: Int,
    onEvent: (LibraryEvent) -> Unit,
): (Int) -> Unit =
    { step ->
        val gravity = (shownAt + step).coerceIn(minimumValue = 0, maximumValue = 2)

        if (gravity != shownAt || isHopperTipPending) {
            val moved = copy(hopperGravity = gravity, isHopperTipPending = false)

            onEvent(LibraryEvent.DisplaySettingsChanged(moved))
        }
    }
