package eu.kanade.tachiyomi.feature.tracking.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.feature.tracking.state.TrackerItem
import eu.kanade.tachiyomi.feature.tracking.state.TrackingSheetEvent

const val TRACKER_ADD_TAG = "tracker_add_"
const val TRACKER_LOGIN_TAG = "tracker_login_"

/** A tracker that does not link the work yet: the whole row adds it, or logs in to it first. */
@Composable
internal fun UnlinkedTrackerRow(
    item: TrackerItem,
    isBusy: Boolean,
    onEvent: (TrackingSheetEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        TrackerIdentity(
            item = item,
            isBusy = isBusy,
            modifier =
                Modifier
                    .weight(1f)
                    .testTag((if (item.isLogged) TRACKER_ADD_TAG else TRACKER_LOGIN_TAG) + item.syncId)
                    .clickable(enabled = !isBusy, role = Role.Button) {
                        onEvent(
                            if (item.isLogged) {
                                TrackingSheetEvent.AddClicked(item.syncId)
                            } else {
                                TrackingSheetEvent.LoginClicked(item.syncId)
                            },
                        )
                    },
        ) {
            Text(
                text = stringResource(if (item.isLogged) R.string.tracking_add else R.string.tracking_log_in),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        if (item.isLogged && item.isPrivateSupported) {
            TachiIconButton(
                icon = ImageVector.vectorResource(R.drawable.ic_add_tracking_private_24dp),
                contentDescription = stringResource(R.string.tracking_add_privately),
                onClick = { onEvent(TrackingSheetEvent.AddClicked(syncId = item.syncId, isPrivate = true)) },
            )
        }
    }
}
