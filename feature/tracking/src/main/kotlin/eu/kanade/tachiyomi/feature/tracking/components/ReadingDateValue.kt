package eu.kanade.tachiyomi.feature.tracking.components

import androidx.compose.runtime.Immutable

/** A reading date of the card, 0 when unset, with the history's date J2K suggests for it. */
@Immutable
internal data class ReadingDateValue(
    val millis: Long,
    val suggestion: Long?,
)
