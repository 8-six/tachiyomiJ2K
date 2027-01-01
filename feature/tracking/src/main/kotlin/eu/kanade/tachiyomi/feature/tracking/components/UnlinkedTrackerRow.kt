package eu.kanade.tachiyomi.feature.tracking.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.feature.tracking.state.TrackerItem
import eu.kanade.tachiyomi.feature.tracking.state.TrackingSheetEvent

const val TRACKER_ADD_TAG = "tracker_add_"
const val TRACKER_LOGIN_TAG = "tracker_login_"

/** What picking a tracker the work is not on does: adds it, or logs in to it first. */
internal val TrackerItem.addEvent: TrackingSheetEvent
    get() = if (isLogged) TrackingSheetEvent.AddClicked(syncId) else TrackingSheetEvent.LoginClicked(syncId)

internal val TrackerItem.addTag: String
    get() = (if (isLogged) TRACKER_ADD_TAG else TRACKER_LOGIN_TAG) + syncId

/** A tracker that does not link the work yet: the whole row adds it, or logs in to it first. */
@Composable
internal fun UnlinkedTrackerRow(
    item: TrackerItem,
    isBusy: Boolean,
    onEvent: (TrackingSheetEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val status =
        when {
            !item.isLogged -> R.string.tracking_not_logged_in
            item.isEnhanced -> R.string.tracking_turned_on
            else -> R.string.tracking_logged_in_mark
        }

    val click =
        Modifier.clickable(
            enabled = !isBusy,
            onClickLabel = stringResource(if (item.isLogged) R.string.tracking_add else R.string.tracking_log_in),
            role = Role.Button,
            onClick = { onEvent(item.addEvent) },
        )

    Row(
        modifier =
            modifier
                .testTag(item.addTag)
                .then(click)
                .padding(end = LocalTachiSpacing.current.scaled(TrackerRowEdge)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TrackerIdentity(item = item, isBusy = isBusy, modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(status),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(TachiTokens.Icon),
        )
    }
}
