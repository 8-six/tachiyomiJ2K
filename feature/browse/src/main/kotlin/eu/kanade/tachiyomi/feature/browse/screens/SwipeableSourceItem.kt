package eu.kanade.tachiyomi.feature.browse.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiSwipeRow
import eu.kanade.tachiyomi.core.ui.components.tachiCardColor
import eu.kanade.tachiyomi.domain.browse.BrowseSourceRow
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.components.SourceListItem

internal const val BROWSE_SWIPE_BACKGROUND_TAG = "browse_swipe_background"

private val SwipeIconPadding = 24.dp

/** A source row that hides its source when swiped to the start, as J2K's Browse list does. */
@Composable
internal fun SwipeableSourceItem(
    row: BrowseSourceRow,
    iconUrl: String?,
    actions: BrowseListActions,
    modifier: Modifier = Modifier,
) {
    TachiSwipeRow(
        onSwipe = { actions.onHide(row.source) },
        modifier = modifier,
        isStartToEndEnabled = false,
        background = { _, _ ->
            Box(
                modifier =
                    Modifier
                        .testTag(BROWSE_SWIPE_BACKGROUND_TAG)
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_visibility_off_24dp),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(end = scaled(SwipeIconPadding)),
                )
            }
        },
    ) {
        SourceMenuHost(row = row, actions = actions) { onLongClick ->
            SourceListItem(
                row = row,
                iconUrl = iconUrl,
                onClick = { actions.onOpen(row.source, false) },
                onLongClick = onLongClick,
                modifier = Modifier.background(tachiCardColor()),
            )
        }
    }
}
