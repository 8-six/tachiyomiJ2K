package eu.kanade.tachiyomi.feature.library.components

import eu.kanade.tachiyomi.feature.library.state.LibraryCategorySwitcher
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent

/**
 * A swipe over the list towards the start: with one category shown it brings the next one in, as in J2K, and past the
 * last one, or with every category shown, it goes on to the page after the library.
 */
internal fun LibraryCategorySwitcher?.swipeAction(
    onEvent: (LibraryEvent) -> Unit,
    onSwipeToNext: () -> Unit,
): (Int) -> Unit =
    { step ->
        val choice = this?.run { choices.getOrNull(current - step) }

        if (choice != null) {
            onEvent(LibraryEvent.CategorySelected(choice.id))
        } else if (step < 0) {
            onSwipeToNext()
        }
    }
