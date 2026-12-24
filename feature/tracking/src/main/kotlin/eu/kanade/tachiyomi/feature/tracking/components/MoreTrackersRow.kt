package eu.kanade.tachiyomi.feature.tracking.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.feature.tracking.R

const val TRACKER_MORE_TRACKERS_TAG = "tracker_more_trackers"

private const val EXPANDED_DEGREES = 180f

/** Unfolds the trackers the user is not logged in to, so a second one is one tap away. */
@Composable
internal fun MoreTrackersRow(
    isExpanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current
    val edge = spacing.scaled(TrackerRowEdge)
    val colors = MaterialTheme.colorScheme
    val arrow by animateFloatAsState(
        targetValue = if (isExpanded) EXPANDED_DEGREES else 0f,
        animationSpec = if (LocalReduceMotion.current) snap() else MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "more trackers arrow",
    )

    Row(
        modifier =
            modifier
                .testTag(TRACKER_MORE_TRACKERS_TAG)
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onToggle)
                .unfolds(isExpanded = isExpanded, onToggle = onToggle)
                .heightIn(min = spacing.rowHeight)
                .padding(start = spacing.scaled(LogoRoom), end = edge),
        horizontalArrangement = Arrangement.spacedBy(edge),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(TrackerLogoSize), contentAlignment = Alignment.Center) {
            Icon(imageVector = Icons.Filled.Add, contentDescription = null, tint = colors.primary)
        }

        Text(
            text = stringResource(R.string.tracking_add_another),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = Icons.Filled.KeyboardArrowDown,
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(TachiTokens.Icon).graphicsLayer { rotationZ = arrow },
        )
    }
}

// A screen reader says whether the trackers are unfolded and can fold them.
private fun Modifier.unfolds(
    isExpanded: Boolean,
    onToggle: () -> Unit,
): Modifier =
    semantics {
        val toggle = {
            onToggle()
            true
        }

        if (isExpanded) collapse(action = toggle) else expand(action = toggle)
    }
