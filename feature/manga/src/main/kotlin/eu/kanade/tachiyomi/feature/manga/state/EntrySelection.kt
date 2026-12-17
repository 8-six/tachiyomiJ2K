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
) {
    val isActive: Boolean
        get() = paths.isNotEmpty()
}
