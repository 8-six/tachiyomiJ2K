package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiSwipeDirection
import eu.kanade.tachiyomi.core.ui.components.TachiSwipeRow
import eu.kanade.tachiyomi.feature.library.R

private val SwipeIconEdge = 24.dp

/**
 * J2K's gesture on a category header: swipe it to the right to refresh that category, to the left to edit the
 * categories. The header springs back each time, since the swipe only asks for the action.
 */
@Composable
internal fun LibrarySwipeHeader(
    isEnabled: Boolean,
    onUpdate: (() -> Unit)?,
    onEditCategories: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val currentUpdate by rememberUpdatedState(onUpdate)
    val currentEdit by rememberUpdatedState(onEditCategories)
    val refreshLabel = stringResource(R.string.library_swipe_refresh)
    val editLabel = stringResource(R.string.library_add_edit_categories)

    TachiSwipeRow(
        // The action runs and the header springs back, so it is never left aside.
        onSwipe = { direction ->
            swipeAction(direction = direction, onUpdate = currentUpdate, onEdit = currentEdit)?.let { run ->
                run()
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        },
        // The swipe has a spoken twin: the same two actions, named, for screen readers.
        modifier =
            modifier.semantics {
                customActions =
                    swipeSemanticActions(
                        isEnabled = isEnabled,
                        update = onUpdate?.let { run -> SwipeLabeledAction(refreshLabel, run) },
                        edit = SwipeLabeledAction(editLabel, onEditCategories),
                    )
            },
        isStartToEndEnabled = isEnabled && onUpdate != null,
        isEndToStartEnabled = isEnabled,
        isSpringingBack = true,
        background = { direction, progress -> SwipeBackground(direction = direction, progress = progress) },
        content = content,
    )
}

private fun swipeAction(
    direction: TachiSwipeDirection,
    onUpdate: (() -> Unit)?,
    onEdit: () -> Unit,
): (() -> Unit)? =
    when (direction) {
        TachiSwipeDirection.START_TO_END -> onUpdate
        TachiSwipeDirection.END_TO_START -> onEdit
    }

@Composable
private fun SwipeBackground(
    direction: TachiSwipeDirection,
    progress: () -> Float,
) {
    val isRefresh = direction == TachiSwipeDirection.START_TO_END

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(horizontal = scaled(SwipeIconEdge))
                .graphicsLayer { alpha = progress().coerceIn(minimumValue = 0f, maximumValue = 1f) },
        contentAlignment = if (isRefresh) Alignment.CenterStart else Alignment.CenterEnd,
    ) {
        Icon(
            imageVector = if (isRefresh) Icons.Default.Refresh else Icons.Default.Edit,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}

private data class SwipeLabeledAction(
    val label: String,
    val run: () -> Unit,
)

private fun swipeSemanticActions(
    isEnabled: Boolean,
    update: SwipeLabeledAction?,
    edit: SwipeLabeledAction,
): List<CustomAccessibilityAction> =
    if (isEnabled) {
        listOfNotNull(update, edit).map { action ->
            CustomAccessibilityAction(action.label) {
                action.run()
                true
            }
        }
    } else {
        emptyList()
    }
