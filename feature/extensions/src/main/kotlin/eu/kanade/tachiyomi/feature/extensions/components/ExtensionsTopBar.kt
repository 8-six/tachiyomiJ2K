package eu.kanade.tachiyomi.feature.extensions.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiFilterChip
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiSearchField
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsEvent
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsUiState
import eu.kanade.tachiyomi.feature.extensions.state.KindFilter

const val EXTENSIONS_REFRESH_TAG = "extensions_refresh"
const val EXTENSIONS_SEARCH_TAG = "extensions_search"
const val EXTENSIONS_REPOS_TAG = "extensions_repos"
const val EXTENSIONS_SETTINGS_TAG = "extensions_settings"
const val EXTENSIONS_LANGUAGES_TAG = "extensions_languages"

/**
 * Back, title, J2K's stores action, refresh and the extension settings, then J2K's extension search and, with both
 * kinds present, the type chips.
 */
@Suppress("LongParameterList") // The state, its events and one callback for each place the bar leads to.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExtensionsTopBar(
    state: ExtensionsUiState,
    onEvent: (ExtensionsEvent) -> Unit,
    onBack: () -> Unit,
    onReposClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        TopAppBar(
            title = { Text(text = stringResource(R.string.extensions_title)) },
            navigationIcon = {
                TachiIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.extensions_back),
                    onClick = onBack,
                )
            },
            actions = {
                LanguagesAction(onEvent = onEvent)
                TachiIconButton(
                    icon = ImageVector.vectorResource(R.drawable.ic_extension_repos_24dp),
                    contentDescription = stringResource(R.string.repos_title),
                    onClick = onReposClick,
                    modifier = Modifier.testTag(EXTENSIONS_REPOS_TAG),
                )
                RefreshAction(state = state, onEvent = onEvent)
                SettingsAction(onClick = onSettingsClick)
            },
        )

        ExtensionsSearch(
            state = state,
            onEvent = onEvent,
            modifier = Modifier.padding(horizontal = TachiTokens.ListHorizontalMargin),
        )
        ExtensionsStatus(state = state, onEvent = onEvent)
    }
}

/** The header of the Extensions page in the Browse sheet: the search and its actions on one row. */
@Composable
internal fun ExtensionsSheetHeader(
    state: ExtensionsUiState,
    onEvent: (ExtensionsEvent) -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = TachiTokens.ListHorizontalMargin, end = 4.dp),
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

// The type chips when both kinds are listed, then the progress of a running read.
@Composable
private fun ExtensionsStatus(
    state: ExtensionsUiState,
    onEvent: (ExtensionsEvent) -> Unit,
) {
    if (state.isShowingKinds) {
        KindChips(selected = state.kind, onPick = { onEvent(ExtensionsEvent.KindPicked(it)) })
    }

    if (state.isRefreshing) {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
    }
}

@Composable
private fun LanguagesAction(onEvent: (ExtensionsEvent) -> Unit) {
    TachiIconButton(
        icon = ImageVector.vectorResource(R.drawable.ic_language_24dp),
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
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier =
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = TachiTokens.ListHorizontalMargin, vertical = 4.dp),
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
