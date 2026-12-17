package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.runtime.Immutable

/** The J2K Recents display options a History row follows, and the time its "Read …" counts from. */
@Immutable
internal data class HistoryRowStyle(
    val isTitleFirst: Boolean,
    val isRemoveButtonShown: Boolean,
    val now: Long,
)
