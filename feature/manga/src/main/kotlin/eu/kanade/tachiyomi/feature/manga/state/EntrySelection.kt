package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable

/**
 * The chapters picked in selection mode, by path. [anchor] is the last chapter picked: a long press on another chapter
 * selects every chapter between the two.
 */
@Immutable
data class EntrySelection(
    val paths: Set<String> = emptySet(),
    val anchor: String? = null,
    /** J2K's custom range: set while the user picks the first and then the last chapter for this action. */
    val rangeAction: EntryBulkAction? = null,
) {
    val isActive: Boolean
        get() = paths.isNotEmpty() || rangeAction != null
}
