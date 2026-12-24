package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.runtime.Immutable

/**
 * The overflow menu's merge entry: "Merged sources" on a merged work, "Merge with…" on any other. The header of a
 * merged work names its [sourceNames], and a tap there opens them too.
 */
@Immutable
data class EntryMerge(
    val isMerged: Boolean = false,
    val sourceNames: String = "",
    val onClick: () -> Unit = {},
)
