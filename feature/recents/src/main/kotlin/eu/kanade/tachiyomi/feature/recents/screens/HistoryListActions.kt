package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.runtime.Stable
import eu.kanade.tachiyomi.core.data.recents.RecentsWork
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.recents.state.HistoryEvent
import eu.kanade.tachiyomi.feature.recents.state.HistoryItem

/** What a History row can ask for: navigation goes to the app, history changes to the ViewModel. */
@Stable
internal data class HistoryListActions(
    val onEvent: (HistoryEvent) -> Unit,
    val onWorkClick: (WorkKey) -> Unit,
    val onChapterClick: (RecentsWork, String) -> Unit,
    val onResetClick: (HistoryResetTarget) -> Unit,
    val onSwipe: (HistoryItem) -> Unit,
)
