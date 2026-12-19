package eu.kanade.tachiyomi.feature.library.components

/** What the category selector does: the arrows, a tap or a long press on each button, and a jump to a category. */
internal data class LibraryHopperActions(
    val onPrevious: () -> Unit,
    val onNext: () -> Unit,
    val onPreviousLongPress: () -> Unit,
    val onNextLongPress: () -> Unit,
    val onJump: (Int) -> Unit,
    val onCenterLongPress: () -> Unit,
)
