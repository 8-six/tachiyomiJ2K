package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.feature.recents.components.HistoryRow
import eu.kanade.tachiyomi.feature.recents.components.HistoryRowAction
import eu.kanade.tachiyomi.feature.recents.components.HistoryRowStyle
import eu.kanade.tachiyomi.feature.recents.state.HistoryEvent
import eu.kanade.tachiyomi.feature.recents.state.HistoryItem

@Composable
internal fun SwipeableHistoryRow(
    item: HistoryItem,
    isExpanded: Boolean,
    style: HistoryRowStyle,
    actions: HistoryListActions,
    modifier: Modifier = Modifier,
) {
    val swipeState = rememberSwipeToDismissBoxState()

    SwipeToDismissBox(
        state = swipeState,
        modifier = modifier,
        enableDismissFromStartToEnd = false,
        onDismiss = { value -> if (value == SwipeToDismissBoxValue.EndToStart) actions.onSwipe(item) },
        backgroundContent = {
            Box(
                modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.errorContainer),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(end = 24.dp),
                )
            }
        },
    ) {
        HistoryRow(
            item = item,
            isExpanded = isExpanded,
            style = style,
            modifier = Modifier.background(MaterialTheme.colorScheme.surface),
            onAction = { action ->
                when (action) {
                    HistoryRowAction.OpenWork -> actions.onWorkClick(item.work.key)
                    is HistoryRowAction.OpenChapter -> actions.onChapterClick(item.work, action.chapterPath)
                    HistoryRowAction.Remove -> actions.onRemoveClick(item)
                    HistoryRowAction.ToggleExpanded -> actions.onEvent(HistoryEvent.ExpandToggled(item.key))
                }
            },
        )
    }
}
