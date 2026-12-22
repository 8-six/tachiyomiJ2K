package eu.kanade.tachiyomi.feature.recents.state

import androidx.compose.runtime.Immutable
import java.time.LocalDate

@Immutable
data class UpcomingDay(
    val date: LocalDate,
    val releases: List<UpcomingRelease>,
)
