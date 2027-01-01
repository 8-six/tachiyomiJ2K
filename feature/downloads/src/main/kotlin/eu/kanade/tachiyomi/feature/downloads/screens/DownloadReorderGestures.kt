package eu.kanade.tachiyomi.feature.downloads.screens

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.feature.downloads.R
import eu.kanade.tachiyomi.core.ui.R as UiR

private const val AUTO_SCROLL_FRAMES_PER_EDGE = 4f
private val AutoScrollEdge = 64.dp
private val DragElevation = 6.dp

/** The handle that drags [row]; [onReorder] gets the new order of its siblings. */
@Composable
internal fun DownloadDragHandle(
    row: DownloadReorderRow,
    reorder: DownloadReorderState,
    onReorder: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
) {
    // The drag outlives recompositions, so it reads the newest rows and callback through these.
    val currentRow by rememberUpdatedState(row)
    val currentOnReorder by rememberUpdatedState(onReorder)

    // A chapter that starts downloading leaves its row, and its gesture ends without a cancel.
    DisposableEffect(row.key, reorder) {
        onDispose { if (reorder.draggedKey == row.key) reorder.cancel() }
    }

    Box(
        modifier =
            modifier.size(TachiTokens.TouchTarget).pointerInput(row.key, reorder) {
                detectVerticalDragGestures(
                    onDragStart = { reorder.start(currentRow) },
                    onVerticalDrag = { change, amount ->
                        change.consume()
                        reorder.drag(amount)
                    },
                    onDragEnd = { reorder.drop()?.let { order -> currentOnReorder(order) } },
                    onDragCancel = reorder::cancel,
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_drag_handle_24dp),
            contentDescription = stringResource(UiR.string.ui_drag_to_reorder),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** The screen reader's way to move a row one place; the first and last rows offer only the way they can go. */
internal fun Modifier.downloadMoveActions(
    row: DownloadReorderRow,
    labels: DownloadMoveLabels,
    onReorder: (List<String>) -> Unit,
): Modifier {
    val place = row.siblings.indexOf(row.key)

    fun move(
        label: String,
        to: Int,
    ): CustomAccessibilityAction? =
        if (to in row.siblings.indices) {
            CustomAccessibilityAction(label) {
                onReorder(row.siblings.toMutableList().apply { add(to, removeAt(place)) })
                true
            }
        } else {
            null
        }

    return semantics {
        customActions =
            listOfNotNull(move(label = labels.up, to = place - 1), move(label = labels.down, to = place + 1))
    }
}

/** Lifts the dragged row above the others with the shadow of [lifted], under the finger; the others take [settled]. */
internal fun Modifier.downloadPlacement(
    rowKey: String,
    reorder: DownloadReorderState,
    lifted: Shape,
    settled: Modifier,
): Modifier =
    if (reorder.draggedKey == rowKey) {
        zIndex(1f).graphicsLayer {
            translationY = reorder.translation()
            shape = lifted
            shadowElevation = DragElevation.toPx()
        }
    } else {
        then(settled)
    }

/** Scrolls the queue while a dragged row is held near its top or bottom edge. */
@Composable
internal fun DownloadAutoScroll(
    reorder: DownloadReorderState,
    listState: LazyListState,
) {
    val edge = with(LocalDensity.current) { AutoScrollEdge.toPx() }
    val maxSpeed = edge / AUTO_SCROLL_FRAMES_PER_EDGE
    val isNearEdge by remember(reorder, edge) {
        derivedStateOf { reorder.scrollSpeed(edge = edge, maxSpeed = maxSpeed) != 0f }
    }

    if (isNearEdge) {
        LaunchedEffect(reorder, listState, edge) {
            while (true) {
                withFrameNanos {}

                listState.scrollBy(reorder.scrollSpeed(edge = edge, maxSpeed = maxSpeed))
                reorder.drag(0f)
            }
        }
    }
}
