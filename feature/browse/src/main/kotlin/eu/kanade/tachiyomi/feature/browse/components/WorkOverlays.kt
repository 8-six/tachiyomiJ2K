package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import eu.kanade.tachiyomi.core.ui.components.checkedNames
import eu.kanade.tachiyomi.feature.browse.state.WorkEvent
import eu.kanade.tachiyomi.feature.browse.state.WorkState

/** What a long press on a work asks and says: its removal, its categories and how it went. */
@Composable
internal fun WorkOverlays(
    state: WorkState,
    snackbar: SnackbarHostState,
    onEvent: (WorkEvent) -> Unit,
) {
    state.notice?.let { notice ->
        SourceNoticeEffect(
            notice = notice,
            snackbar = snackbar,
            onShow = { onEvent(WorkEvent.NoticeShown) },
            onUndo = { onEvent(WorkEvent.RemovalUndone) },
            removals = state.removals,
        )
    }

    state.removal?.let { item ->
        SourceRemoveDialog(
            item = item,
            onConfirm = { onEvent(WorkEvent.RemovalConfirmed) },
            onDismiss = { onEvent(WorkEvent.RemovalDismissed) },
        )
    }

    state.categoryPick?.let { pick ->
        SourceCategorySheet(
            pick = pick,
            onPick = { states -> onEvent(WorkEvent.CategoriesPicked(states.checkedNames())) },
            onDismiss = { onEvent(WorkEvent.CategoryPickDismissed) },
        )
    }
}
