package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiFilterChip
import eu.kanade.tachiyomi.core.ui.components.fadesAtEdges
import eu.kanade.tachiyomi.feature.recents.R
import kotlinx.coroutines.flow.first

private val RowPadding = 16.dp

/**
 * J2K's Grouped, All, History and Updates row above the feed plus the release calendar, so the view is one tap away
 * in portrait.
 */
@Composable
internal fun RecentsModeTabs(
    selected: RecentsViewTab,
    onSelect: (RecentsViewTab) -> Unit,
    modifier: Modifier = Modifier,
    scroll: ScrollState = rememberScrollState(),
) {
    val requester = remember { BringIntoViewRequester() }

    var chipSize by remember { mutableStateOf(IntSize.Zero) }
    val rowPadding = LocalTachiSpacing.current.scaled(RowPadding)
    val edge = with(LocalDensity.current) { rowPadding.toPx() }

    // The row scrolls, so a view opened from elsewhere may have its chip out of sight. The chip keeps the row's
    // padding on both sides instead of touching the edge of the screen.
    LaunchedEffect(selected) {
        val size = snapshotFlow { chipSize }.first { it != IntSize.Zero }

        requester.bringIntoView(Rect(left = -edge, top = 0f, right = size.width + edge, bottom = size.height.toFloat()))
    }

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .fadesAtEdges(scroll)
                .horizontalScroll(scroll)
                .padding(
                    horizontal = LocalTachiSpacing.current.scaled(RowPadding),
                    vertical = LocalTachiSpacing.current.scaled(4.dp),
                ),
        horizontalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.scaled(8.dp)),
    ) {
        RecentsViewTab.entries.forEach { tab ->
            TachiFilterChip(
                label = stringResource(tab.labelRes()),
                selected = tab == selected,
                onClick = { onSelect(tab) },
                modifier =
                    if (tab == selected) {
                        Modifier.bringIntoViewRequester(requester).onSizeChanged { chipSize = it }
                    } else {
                        Modifier
                    },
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
        RecentsViewTab.UPCOMING -> R.string.recents_upcoming
    }
