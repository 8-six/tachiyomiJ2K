package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.runtime.Immutable

/** Where a source is among the [count] of its merge. */
@Immutable
internal data class MergedSourcePlace(
    val index: Int,
    val count: Int,
) {
    val isFirst: Boolean get() = index == 0

    val isLast: Boolean get() = index == count - 1

    // One source has no order to change, and a merge keeps at least one.
    val isAlone: Boolean get() = count == 1
}
