package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.runtime.Immutable

/** The J2K Recents display options a History row follows, and the time its "Read …" counts from. */
@Immutable
internal data class HistoryRowStyle(
    val isTitleFirst: Boolean,
    val isRemoveButtonShown: Boolean,
    val now: Long,
    /** Recents names the last chapter read in the date line and has no fold to open. */
    val areExtrasShown: Boolean = true,
    val isUniformCovers: Boolean = true,
    val isOutlineOnCovers: Boolean = true,
)
