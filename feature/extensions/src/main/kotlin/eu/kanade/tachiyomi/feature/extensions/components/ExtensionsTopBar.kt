package eu.kanade.tachiyomi.feature.extensions.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiFilterChip
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiSearchField
import eu.kanade.tachiyomi.core.ui.components.trailingIconEdge
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsEvent
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsUiState
import eu.kanade.tachiyomi.feature.extensions.state.KindFilter

const val EXTENSIONS_REFRESH_TAG = "extensions_refresh"
const val EXTENSIONS_SEARCH_TAG = "extensions_search"
const val EXTENSIONS_SETTINGS_TAG = "extensions_settings"
const val EXTENSIONS_LANGUAGES_TAG = "extensions_languages"

/** What a page of the Browse sheet leaves under the tabs. */
internal val SheetPageTop = 12.dp

/** The header of the Extensions page in the Browse sheet: the search and its actions on one row. */
@Composable
internal fun ExtensionsSheetHeader(
    state: ExtensionsUiState,
    onEvent: (ExtensionsEvent) -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current

    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier.padding(
                    start = TachiTokens.ListHorizontalMargin,
                    end = TachiTokens.ListHorizontalMargin + spacing.trailingIconEdge,
                    top = spacing.scaled(SheetPageTop),
                ),
        ) {
            ExtensionsSearch(state = state, onEvent = onEvent, modifier = Modifier.weight(1f))
            LanguagesAction(onEvent = onEvent)
            RefreshAction(state = state, onEvent = onEvent)
            SettingsAction(onClick = onSettingsClick)
        }

        ExtensionsStatus(state = state, onEvent = onEvent)
    }
}

@Composable
private fun ExtensionsSearch(
    state: ExtensionsUiState,
    onEvent: (ExtensionsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiSearchField(
        query = state.query,
        onQueryChange = { onEvent(ExtensionsEvent.QueryChanged(it)) },
        placeholder = stringResource(R.string.extensions_search),
        clearContentDescription = stringResource(R.string.extensions_search_clear),
        modifier = modifier.testTag(EXTENSIONS_SEARCH_TAG),
    )
}

// The type chips when both kinds are listed.
@Composable
private fun ExtensionsStatus(
    state: ExtensionsUiState,
    onEvent: (ExtensionsEvent) -> Unit,
) {
    if (state.isShowingKinds) {
        KindChips(selected = state.kind, onPick = { onEvent(ExtensionsEvent.KindPicked(it)) })
    }
}

@Composable
private fun LanguagesAction(onEvent: (ExtensionsEvent) -> Unit) {
    TachiIconButton(
        icon = ImageVector.vectorResource(R.drawable.ic_filter_list_24dp),
        contentDescription = stringResource(R.string.extensions_filter_languages),
        onClick = { onEvent(ExtensionsEvent.LanguagesClicked) },
        modifier = Modifier.testTag(EXTENSIONS_LANGUAGES_TAG),
    )
}

@Composable
private fun RefreshAction(
    state: ExtensionsUiState,
    onEvent: (ExtensionsEvent) -> Unit,
) {
    TachiIconButton(
        icon = Icons.Default.Refresh,
        contentDescription = stringResource(R.string.extensions_refresh),
        onClick = { onEvent(ExtensionsEvent.Refreshed) },
        enabled = !state.isRefreshing,
        modifier = Modifier.testTag(EXTENSIONS_REFRESH_TAG),
    )
}

@Composable
private fun SettingsAction(onClick: () -> Unit) {
    TachiIconButton(
        icon = Icons.Default.Settings,
        contentDescription = stringResource(R.string.extensions_settings),
        onClick = onClick,
        modifier = Modifier.testTag(EXTENSIONS_SETTINGS_TAG),
    )
}

@Composable
private fun KindChips(
    selected: KindFilter,
    onPick: (KindFilter) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(scaled(8.dp)),
        modifier =
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = TachiTokens.ListHorizontalMargin, vertical = scaled(4.dp)),
    ) {
        KindFilter.entries.forEach { kind ->
            TachiFilterChip(
                label = stringResource(kind.label()),
                selected = kind == selected,
                onClick = { onPick(kind) },
            )
        }
    }
}

private fun KindFilter.label(): Int =
    when (this) {
        KindFilter.ALL -> R.string.extensions_kind_all
        KindFilter.MANGA -> R.string.extensions_kind_manga
        KindFilter.NOVEL -> R.string.extensions_kind_novel
    }
