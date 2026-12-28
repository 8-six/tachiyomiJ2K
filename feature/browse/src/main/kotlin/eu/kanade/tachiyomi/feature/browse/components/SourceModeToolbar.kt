package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiToggleButton
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.state.SourceEvent
import eu.kanade.tachiyomi.feature.browse.state.SourceUiState
import eu.kanade.tachiyomi.core.ui.R as UiR

const val SOURCE_POPULAR_TAG = "source_popular"
const val SOURCE_LATEST_TAG = "source_latest"
const val SOURCE_FILTER_TAG = "source_filter"

private val ButtonGap = 4.dp
private val LabelGap = 8.dp

/** J2K's floating Popular, Latest and Filter buttons under the results, as an expressive floating toolbar. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SourceModeToolbar(
    state: SourceUiState,
    onEvent: (SourceEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isFilterChanged = state.appliedFilters != state.defaultFilters

    HorizontalFloatingToolbar(
        expanded = true,
        modifier = modifier,
        colors = FloatingToolbarDefaults.standardFloatingToolbarColors(),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(scaled(ButtonGap))) {
            ModeButton(
                label = stringResource(R.string.source_popular),
                icon = R.drawable.ic_heart_24dp,
                isChecked = !state.isLatest && !state.isFiltered,
                onClick = { onEvent(SourceEvent.PopularSelected) },
                modifier = Modifier.testTag(SOURCE_POPULAR_TAG),
            )

            if (state.hasLatest) {
                ModeButton(
                    label = stringResource(R.string.browse_latest),
                    icon = R.drawable.ic_schedule_24dp,
                    isChecked = state.isLatest && !state.isFiltered,
                    onClick = { onEvent(SourceEvent.LatestSelected) },
                    modifier = Modifier.testTag(SOURCE_LATEST_TAG),
                )
            }

            if (state.hasFilters) {
                ModeButton(
                    label = stringResource(UiR.string.ui_filter),
                    icon = R.drawable.ic_filter_list_24dp,
                    isChecked = isFilterChanged,
                    onClick = { onEvent(SourceEvent.FilterSheetOpened) },
                    modifier = Modifier.testTag(SOURCE_FILTER_TAG),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ModeButton(
    label: String,
    icon: Int,
    isChecked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // The running list shows its name; the others are only an icon, and say it on a long press.
    TachiTooltip(label = label, isEnabled = !isChecked) {
        TachiToggleButton(
            checked = isChecked,
            onCheckedChange = { onClick() },
            modifier = modifier.heightIn(min = TachiTokens.TouchTarget),
            // As round as the toolbar around it, chosen, held or not.
            shapes =
                ToggleButtonShapes(
                    shape = ToggleButtonDefaults.shape,
                    pressedShape = ToggleButtonDefaults.shape,
                    checkedShape = ToggleButtonDefaults.shape,
                ),
            colors =
                ToggleButtonDefaults.colors(
                    checkedContainerColor = MaterialTheme.colorScheme.primary,
                    checkedContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
        ) {
            // Only the running list is named, so three buttons fit at any font size; the others are named for TalkBack.
            Icon(
                painter = painterResource(icon),
                contentDescription = label.takeUnless { isChecked },
                modifier = Modifier.size(TachiTokens.Icon),
            )

            if (isChecked) {
                Spacer(Modifier.width(LabelGap))
                Text(text = label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
        }
    }
}
