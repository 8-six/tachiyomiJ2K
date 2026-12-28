package eu.kanade.tachiyomi.feature.recents.state

import androidx.compose.runtime.Immutable
import java.time.LocalDate
import java.time.YearMonth

@Immutable
data class UpcomingUiState(
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
    /** Every day with a predicted release, the soonest first. */
    val days: List<UpcomingDay> = emptyList(),
    val kindFilter: RecentsKindFilter = RecentsKindFilter.ALL,
    /** Without a novel there is no type to choose. */
    val hasNovels: Boolean = false,
    val isOutlineOnCovers: Boolean = true,
)

/** Predictions lose their worth with distance, so the page ends two months after the current one. */
internal fun lastUpcomingDay(today: LocalDate): LocalDate = YearMonth.from(today).plusMonths(2).atEndOfMonth()
