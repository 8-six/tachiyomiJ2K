package eu.kanade.tachiyomi.feature.tracking.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.feature.tracking.state.TrackingSheetEvent
import eu.kanade.tachiyomi.feature.tracking.state.TrackingSheetUiState

const val TRACKING_EDIT_ALL_TAG = "tracking_edit_all"
const val TRACKING_REFRESH_TAG = "tracking_refresh"

/**
 * The sheet's title with J2K's "Edit trackers" and "Refresh tracking", which its details menu keeps. Both need a
 * linked tracker, as there.
 */
@Composable
internal fun TrackingSheetHeader(
    state: TrackingSheetUiState,
    onEvent: (TrackingSheetEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = spacing.rowHeight)
                .padding(
                    start = if (state.isEditing) spacing.small else TachiTokens.ListHorizontalMargin,
                    end = spacing.small,
                ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (state.isEditing) {
            TachiIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.tracking_back),
                onClick = { onEvent(TrackingSheetEvent.EditorToggled(isOpen = false)) },
            )
        }

        Text(
            text = stringResource(if (state.isEditing) R.string.tracking_edit_all else R.string.tracking_title),
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).semantics { heading() },
        )

        if (state.linkedCount > 0) {
            if (!state.isEditing) {
                TachiIconButton(
                    icon = Icons.Filled.Edit,
                    contentDescription = stringResource(R.string.tracking_edit_all),
                    onClick = { onEvent(TrackingSheetEvent.EditorToggled(isOpen = true)) },
                    modifier = Modifier.testTag(TRACKING_EDIT_ALL_TAG),
                )
            }

            TachiIconButton(
                icon = Icons.Filled.Refresh,
                contentDescription = stringResource(R.string.tracking_refresh),
                onClick = { onEvent(TrackingSheetEvent.RefreshClicked) },
                enabled = !state.isRefreshing,
                modifier = Modifier.testTag(TRACKING_REFRESH_TAG),
            )
        }
    }
}
