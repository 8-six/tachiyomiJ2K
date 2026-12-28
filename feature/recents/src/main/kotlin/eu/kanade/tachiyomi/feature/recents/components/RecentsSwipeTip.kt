package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiSwipeRow
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.feature.recents.R

const val RECENTS_SWIPE_TIP_TAG = "recents_swipe_tip"

/** Tells once that the rows can be swiped. The cross and a swipe of its own both dismiss it for good. */
@Composable
internal fun RecentsSwipeTip(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiSwipeRow(
        onSwipe = { onDismiss() },
        background = { _, _ -> },
        modifier = modifier.padding(top = scaled(8.dp)).testTag(RECENTS_SWIPE_TIP_TAG),
    ) {
        Row(
            modifier =
                Modifier
                    .tachiCardRow(isFirst = true, isLast = true)
                    .padding(start = TachiTokens.ListHorizontalMargin, end = scaled(4.dp)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(TachiTokens.Icon),
            )
            Text(
                text = stringResource(R.string.recents_swipe_tip),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f).padding(horizontal = scaled(12.dp), vertical = scaled(12.dp)),
            )
            TachiIconButton(
                icon = Icons.Default.Close,
                contentDescription = stringResource(R.string.recents_swipe_tip_dismiss),
                onClick = onDismiss,
            )
        }
    }
}
