package eu.kanade.tachiyomi.feature.settings.components

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import eu.kanade.tachiyomi.core.designsystem.theme.tachiFoldExit
import eu.kanade.tachiyomi.core.designsystem.theme.tachiUnfoldEnter
import eu.kanade.tachiyomi.core.ui.components.TachiCardDepth
import eu.kanade.tachiyomi.core.ui.components.TachiSettingRow
import eu.kanade.tachiyomi.core.ui.components.TachiSettingTitle

private const val HALF_TURN = 180f

/** The row that folds and unfolds the [SettingsExpandableRow]s after it, marked while one of them is changed. */
@Suppress("LongParameterList") // The two texts and the two marks of one row.
@Composable
internal fun SettingsExpandableHeader(
    @StringRes titleRes: Int,
    @StringRes summaryRes: Int,
    isExpanded: Boolean,
    isModified: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val turn by animateFloatAsState(
        targetValue = if (isExpanded) HALF_TURN else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "expand arrow",
    )

    TachiSettingRow(
        supportingContent = { Text(text = stringResource(summaryRes)) },
        trailingContent = {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.graphicsLayer { rotationZ = turn },
            )
        },
        modifier =
            modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onToggle)
                // TalkBack says whether the rows show from the action offered.
                .semantics {
                    val toggle = {
                        onToggle()
                        true
                    }

                    if (isExpanded) collapse(action = toggle) else expand(action = toggle)
                },
    ) {
        TachiSettingTitle(title = stringResource(titleRes), isModified = isModified)
    }
}

/** A row that shows only while its header is open; each is its own card, so the gaps between rows stay. */
@Composable
internal fun SettingsExpandableRow(
    isExpanded: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = isExpanded,
        modifier = modifier,
        enter = tachiUnfoldEnter(),
        exit = tachiFoldExit(),
    ) {
        TachiCardDepth(content = content)
    }
}
