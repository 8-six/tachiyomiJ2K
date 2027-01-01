package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.LocalBottomBarPadding
import eu.kanade.tachiyomi.core.ui.components.TachiLinearProgress
import eu.kanade.tachiyomi.core.ui.components.rememberSteadyProgress
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.feature.recents.state.RecentsQueue
import eu.kanade.tachiyomi.feature.recents.state.RecentsQueueHold

const val RECENTS_QUEUE_TAG = "recents_queue"

private val Corner = 16.dp
private val PullDistance = 24.dp

@Suppress("ktlint:tachi:fixed-shape") // The handle of Material's sheet.
private val Handle = DpSize(width = 32.dp, height = 4.dp)
private const val HANDLE_ALPHA = 0.4f

/** The chapter being downloaded, on top of the navigation bar. A tap or a pull up opens the whole queue. */
@Composable
internal fun RecentsQueueStrip(
    queue: RecentsQueue,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .testTag(RECENTS_QUEUE_TAG)
                .fillMaxWidth()
                .barBackground()
                .pullUp(onOpen)
                .clickable(
                    onClickLabel = stringResource(R.string.recents_download_queue),
                    role = Role.Button,
                    onClick = onOpen,
                ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier =
                Modifier
                    .padding(top = scaled(8.dp))
                    .size(Handle)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = HANDLE_ALPHA), CircleShape),
        )
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = TachiTokens.ListHorizontalMargin, vertical = scaled(8.dp)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = queue.text(),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = scaled(12.dp)),
            )
            Text(
                text = stringResource(R.string.recents_queue_position, queue.position, queue.total),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // The next chapter starts from its own progress instead of from where the last one ended.
        key(queue.workTitle, queue.chapterTitle) {
            TachiLinearProgress(modifier = Modifier.fillMaxWidth(), progress = rememberSteadyProgress(queue.progress))
        }
    }
}

// A quick pull counts however short: this many times the distance in a second.
private const val FLING = 5

// On under the bar, which slides away and leaves the strip over the system's navigation.
@Composable
private fun Modifier.barBackground(): Modifier {
    val color = NavigationBarDefaults.containerColor
    val below = LocalBottomBarPadding.current

    return drawBehind {
        drawRoundRect(
            color = color,
            size = Size(width = size.width, height = size.height + below.toPx() + Corner.toPx()),
            cornerRadius = CornerRadius(Corner.toPx()),
        )
    }
}

@Composable
private fun Modifier.pullUp(onOpen: () -> Unit): Modifier {
    val distance = with(LocalDensity.current) { PullDistance.toPx() }
    var pulled by remember { mutableFloatStateOf(0f) }

    return draggable(
        state = rememberDraggableState { delta -> pulled += delta },
        orientation = Orientation.Vertical,
        onDragStarted = { pulled = 0f },
        onDragStopped = { velocity ->
            val isFlung = pulled < 0f && velocity < -distance * FLING

            if (isFlung || pulled <= -distance) onOpen()
        },
    )
}

@Composable
@ReadOnlyComposable
private fun RecentsQueue.text(): String =
    when (hold) {
        RecentsQueueHold.PAUSED -> stringResource(R.string.recents_downloads_paused)
        RecentsQueueHold.WAITING_FOR_WIFI -> stringResource(R.string.recents_downloads_waiting_wifi)
        null -> stringResource(R.string.recents_downloading, workTitle, chapterTitle)
    }
