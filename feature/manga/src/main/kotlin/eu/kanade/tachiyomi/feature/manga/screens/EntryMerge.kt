package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.runtime.Immutable

/** The overflow menu's merge entry: "Merged sources" on a merged work, "Merge with…" on any other. */
@Immutable
data class EntryMerge(
    val isMerged: Boolean = false,
    val onClick: () -> Unit = {},
)
