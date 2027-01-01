package eu.kanade.tachiyomi.feature.tracking.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.tachiItemColors
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.feature.tracking.state.FieldTracker
import eu.kanade.tachiyomi.core.ui.R as UiR

const val TRACKER_PRIORITY_TAG = "tracker_priority_"
const val TRACKER_PRIORITY_HANDLE_TAG = "tracker_priority_handle_"

// The handle sits where the one of a category does.
private val HandleSlot = 32.dp
private val HandleEdge = 8.dp
private val LogoGap = 8.dp

private const val UNUSED_ALPHA = 0.5f

/**
 * A tracker of the priority list: its handle and logo, and its name over the details it provides. [handleModifier]
 * carries the drag, so a scroll on the rest of the row still scrolls the page.
 */
@Composable
internal fun TrackerPriorityRow(
    tracker: FieldTracker,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    handleModifier: Modifier = Modifier,
) {
    val shade = Modifier.alpha(if (tracker.isUsed) 1f else UNUSED_ALPHA)

    TachiListItem(
        modifier =
            modifier
                .clickable(role = Role.Button, onClick = onClick)
                .testTag(TRACKER_PRIORITY_TAG + tracker.syncId),
        colors = tachiItemColors(),
        startEdge = HandleEdge,
        leadingContent = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(scaled(LogoGap)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.size(HandleSlot), contentAlignment = Alignment.Center) {
                    Handle(modifier = handleModifier.testTag(TRACKER_PRIORITY_HANDLE_TAG + tracker.syncId))
                }

                TrackerLogo(syncId = tracker.syncId, modifier = shade, size = TrackerLogoSize)
            }
        },
        supportingContent = {
            Text(
                text =
                    if (tracker.isUsed) {
                        providedSummary(tracker.fields)
                    } else {
                        stringResource(R.string.tracker_details_unused)
                    },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
    ) {
        Text(text = tracker.name, modifier = shade)
    }
}

@Composable
private fun Handle(modifier: Modifier = Modifier) {
    Box(modifier = modifier.requiredSize(TachiTokens.TouchTarget), contentAlignment = Alignment.Center) {
        Icon(
            painter = painterResource(R.drawable.ic_drag_handle_24dp),
            contentDescription = stringResource(UiR.string.ui_drag_to_reorder),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
