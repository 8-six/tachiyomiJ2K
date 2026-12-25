package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiSectionTitle
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.feature.recents.state.RecentsGroup

/** J2K's `RecentMangaHeaderItem`: "Continue reading", "New chapters" or "Newly added". */
@Composable
internal fun RecentsGroupHeader(
    group: RecentsGroup,
    modifier: Modifier = Modifier,
) {
    val title =
        when (group) {
            RecentsGroup.CONTINUE_READING -> R.string.recents_continue_reading
            RecentsGroup.NEW_CHAPTERS -> R.string.recents_new_chapters
            RecentsGroup.NEW_ADDITIONS -> R.string.recents_newly_added
        }

    TachiSectionTitle(title = stringResource(title), modifier = modifier, isOverCards = false)
}
