package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.TachiFilterChip
import eu.kanade.tachiyomi.feature.recents.R

/** J2K's Grouped, All, History and Updates row above the feed, so the view is one tap away in portrait. */
@Composable
fun RecentsModeTabs(
    selected: RecentsViewTab,
    onSelect: (RecentsViewTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RecentsViewTab.entries.forEach { tab ->
            TachiFilterChip(
                label = stringResource(tab.labelRes()),
                selected = tab == selected,
                onClick = { onSelect(tab) },
            )
        }
    }
}

private fun RecentsViewTab.labelRes(): Int =
    when (this) {
        RecentsViewTab.GROUPED -> R.string.recents_view_grouped
        RecentsViewTab.ALL -> R.string.recents_view_all
        RecentsViewTab.HISTORY -> R.string.recents_history
        RecentsViewTab.UPDATES -> R.string.recents_updates
    }
