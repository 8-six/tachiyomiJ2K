package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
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

    val spacing = LocalTachiSpacing.current

    Text(
        text = stringResource(title),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier =
            modifier
                .padding(horizontal = LocalTachiSpacing.current.scaled(RecentsRowHorizontal))
                .padding(top = spacing.extraSmall, bottom = spacing.small)
                .semantics { heading() },
    )
}
