package eu.kanade.tachiyomi.feature.more.components

import androidx.compose.runtime.Immutable
import java.time.LocalDate

/** What the read duration header does: move the period, pick a range or highlight a day. */
@Immutable
internal data class StatsPeriodActions(
    val onMove: (weeks: Int) -> Unit,
    val onShift: (days: Int) -> Unit,
    val onSelectRange: (start: LocalDate, end: LocalDate) -> Unit,
    val onSelectDay: (LocalDate) -> Unit,
)
