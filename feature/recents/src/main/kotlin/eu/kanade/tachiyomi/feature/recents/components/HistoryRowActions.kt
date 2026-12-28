package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.feature.recents.screens.RecentsLinks
import eu.kanade.tachiyomi.feature.recents.state.HistoryChapter
import eu.kanade.tachiyomi.feature.recents.state.HistoryEvent
import eu.kanade.tachiyomi.feature.recents.state.HistoryItem

/** What the rows of the History do. */
@Immutable
internal data class HistoryRowActions(
    val onEvent: (HistoryEvent) -> Unit,
    val links: RecentsLinks,
    /** Removes the read dates at once, with an undo. */
    val onRemove: (HistoryItem, List<HistoryChapter>) -> Unit,
    /** Asks whether to remove one chapter or the whole series. */
    val onReset: (HistoryItem, HistoryChapter) -> Unit,
)
