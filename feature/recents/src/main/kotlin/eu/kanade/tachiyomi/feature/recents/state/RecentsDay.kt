package eu.kanade.tachiyomi.feature.recents.state

import androidx.compose.runtime.Immutable
import java.time.LocalDate

@Immutable
data class RecentsDay(
    val date: LocalDate,
    val items: List<RecentsItem>,
)
