package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.runtime.Stable
import eu.kanade.tachiyomi.core.data.recents.RecentsWork
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.recents.state.UpdatesEvent
import eu.kanade.tachiyomi.feature.recents.state.UpdatesItem

/** What an Updates row can ask for: navigation goes to the app, read changes to the ViewModel. */
@Stable
internal data class UpdatesListActions(
    val onEvent: (UpdatesEvent) -> Unit,
    val onWorkClick: (WorkKey) -> Unit,
    val onChapterClick: (RecentsWork, String) -> Unit,
    val onSwipe: (UpdatesItem) -> Unit,
)
