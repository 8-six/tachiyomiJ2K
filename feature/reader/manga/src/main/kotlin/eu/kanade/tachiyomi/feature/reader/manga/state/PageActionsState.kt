package eu.kanade.tachiyomi.feature.reader.manga.state

import androidx.compose.runtime.Immutable

/** The long-press sheet, the cover question, the message after an action and a page waiting for the share sheet. */
@Immutable
data class PageActionsState(
    val sheet: LongPressedPages? = null,
    /** The page waiting for the user to confirm it as the cover. */
    val coverPage: Int? = null,
    val message: PageActionMessage? = null,
    val share: PageShare? = null,
)
