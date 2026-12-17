package eu.kanade.tachiyomi.feature.browse.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.domain.browse.BrowseSourceRow
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.components.SourceListItem
import eu.kanade.tachiyomi.feature.browse.state.BrowseEvent

private val SwipeIconPadding = 24.dp

/** A source row that hides its source when swiped to the start, as J2K's Browse list does. */
@Composable
internal fun SwipeableSourceItem(
    row: BrowseSourceRow,
    iconUrl: String?,
    actions: BrowseListActions,
    modifier: Modifier = Modifier,
) {
    val swipeState = rememberSwipeToDismissBoxState()

    SwipeToDismissBox(
        state = swipeState,
        modifier = modifier,
        enableDismissFromStartToEnd = false,
        onDismiss = { value -> if (value == SwipeToDismissBoxValue.EndToStart) actions.onHide(row.source) },
        backgroundContent = {
            Box(
                modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_visibility_off_24dp),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(end = SwipeIconPadding),
                )
            }
        },
    ) {
        SourceListItem(
            row = row,
            iconUrl = iconUrl,
            onClick = { actions.onOpen(row.source, false) },
            onLatestClick = { actions.onOpen(row.source, true) },
            onPinClick = { actions.onEvent(BrowseEvent.PinToggled(row.source.id)) },
            modifier = Modifier.background(MaterialTheme.colorScheme.surface),
        )
    }
}
