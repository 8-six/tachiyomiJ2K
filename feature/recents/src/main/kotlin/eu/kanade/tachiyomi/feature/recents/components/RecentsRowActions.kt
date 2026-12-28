package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.feature.recents.screens.RecentsLinks
import eu.kanade.tachiyomi.feature.recents.state.RecentsEvent
import eu.kanade.tachiyomi.feature.recents.state.RecentsItem
import eu.kanade.tachiyomi.feature.recents.state.RecentsItemChapter

/** What the rows of Recents do. */
@Immutable
internal data class RecentsRowActions(
    val onEvent: (RecentsEvent) -> Unit,
    val links: RecentsLinks,
    /** Turns the chapters read, or unread when all of them are read. */
    val onReadToggle: (RecentsItem, List<RecentsItemChapter>) -> Unit,
)
