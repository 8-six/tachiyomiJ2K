package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.runtime.Immutable

/** The J2K Recents display options an Updates row follows, and the time its dates count from. */
@Immutable
internal data class UpdatesRowStyle(
    val isTitleFirst: Boolean,
    val isUpdatedTimeShown: Boolean,
    val isSortedByFetch: Boolean,
    val now: Long,
    val isUniformCovers: Boolean = true,
    val isOutlineOnCovers: Boolean = true,
)
