package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
import eu.kanade.tachiyomi.core.ui.components.TachiGroupBreak
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiSearchBar
import eu.kanade.tachiyomi.core.ui.components.TachiSettingRow
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.core.ui.components.onlyBottom
import eu.kanade.tachiyomi.core.ui.components.rememberLinkHandler
import eu.kanade.tachiyomi.core.ui.components.rememberSearchField
import eu.kanade.tachiyomi.core.ui.components.rememberTypingEnd
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.core.ui.components.tachiSearchCardPlace
import eu.kanade.tachiyomi.core.ui.components.withoutBottom
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.SettingsLinks
import eu.kanade.tachiyomi.feature.settings.SettingsSection
import eu.kanade.tachiyomi.feature.settings.components.SettingsScaffold
import eu.kanade.tachiyomi.feature.settings.components.SettingsSectionRow
import eu.kanade.tachiyomi.feature.settings.state.SETTINGS_SECTION_GROUPS
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedUiState
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsSearchEntries
import eu.kanade.tachiyomi.feature.settings.state.SettingsSearchEntry
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import eu.kanade.tachiyomi.feature.settings.state.search
import eu.kanade.tachiyomi.feature.settings.state.settingsSearchIndex
import eu.kanade.tachiyomi.core.ui.R as UiR

/**
 * J2K's main settings page: the sections in groups, and a search over every section and row. A hit opens its
 * section with the row's key, so the section can scroll to the row and flash it. [advanced] holds the values of the
 * Advanced rows, and [otherEntries] reads the rows of the pages this module does not draw,
 * only while something is searched.
 */
@Suppress("LongParameterList") // The two states search reads, with the page's usual callbacks.
@Composable
fun SettingsMainContent(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    onSectionSelect: (SettingsSection, String?) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    advanced: SettingsAdvancedUiState = SettingsAdvancedUiState(),
    otherEntries: @Composable () -> SettingsSearchEntries = { SettingsSearchEntries() },
) {
    val uriHandler = rememberLinkHandler()
    val listScroll = rememberScrollState()

    SettingsScaffold(
        titleRes = R.string.settings,
        onBack = onBack,
        modifier = modifier,
        isBarTinted = false,
        actions = { HelpButton(onClick = { uriHandler.openUri(SettingsLinks.HELP) }) },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding.withoutBottom())) {
            TachiSearchBar(
                field =
                    rememberSearchField(state.searchQuery) { query ->
                        onEvent(SettingsEvent.SearchQueryChanged(query))
                    },
                hint = stringResource(R.string.search_settings),
                clearLabel = stringResource(UiR.string.ui_clear_search),
                onSearch = rememberTypingEnd(),
                modifier = Modifier.tachiSearchCardPlace(),
            )

            if (state.searchQuery.isBlank()) {
                SettingsSectionList(
                    isIconsVisible = state.isSettingsIconsVisible,
                    onSectionSelect = { section -> onSectionSelect(section, null) },
                    modifier = Modifier.fillMaxSize().verticalScroll(listScroll).padding(padding.onlyBottom()),
                )
            } else {
                SettingsSearchResults(
                    query = state.searchQuery,
                    index = rememberSearchIndex(state = state, advanced = advanced, otherEntries = otherEntries()),
                    onOpen = { entry -> onSectionSelect(entry.section, entry.key) },
                    modifier = Modifier.fillMaxSize(),
                    bottomRoom = padding.calculateBottomPadding(),
                )
            }
        }
    }
}

@Composable
private fun HelpButton(onClick: () -> Unit) {
    TachiTooltip(label = stringResource(R.string.help)) {
        TachiIconButton(onClick = onClick, modifier = Modifier.heightIn(min = TachiTokens.TouchTarget)) {
            Icon(
                painter = painterResource(R.drawable.ic_help_outline_24dp),
                contentDescription = stringResource(R.string.help),
            )
        }
    }
}

// The labels of every row are read once per change of the settings, not once per typed letter.
@Composable
private fun rememberSearchIndex(
    state: SettingsUiState,
    advanced: SettingsAdvancedUiState,
    otherEntries: SettingsSearchEntries,
): SettingsSearchEntries {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val resources = LocalResources.current
    val settings = state.copy(searchQuery = "")

    return remember(context, configuration, resources, settings, advanced, otherEntries) {
        val live = settingsLiveTexts(context = context, resources = resources, state = settings, advanced = advanced)

        SettingsSearchEntries(settingsSearchIndex(resources = resources, live = live) + otherEntries.entries)
    }
}

@Composable
private fun SettingsSearchResults(
    query: String,
    index: SettingsSearchEntries,
    onOpen: (SettingsSearchEntry) -> Unit,
    bottomRoom: Dp,
    modifier: Modifier = Modifier,
) {
    val results = remember(index, query) { index.entries.search(query) }

    if (results.isEmpty()) {
        EmptyState(
            title = stringResource(R.string.no_results_found),
            modifier = modifier,
            icon = Icons.Default.Search,
        )

        return
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(top = scaled(8.dp), bottom = scaled(8.dp) + bottomRoom),
    ) {
        itemsIndexed(
            items = results,
            key = { _, entry -> "${entry.section}/${entry.key.orEmpty()}" },
        ) { position, entry ->
            SearchResultRow(
                entry = entry,
                onClick = { onOpen(entry) },
                modifier = Modifier.tachiCardRow(isFirst = position == 0, isLast = position == results.lastIndex),
            )
        }
    }
}

@Composable
private fun SearchResultRow(
    entry: SettingsSearchEntry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // The row draws its own card color, which the shape around it cuts.
    Box(modifier = modifier) {
        TachiSettingRow(
            supportingContent = {
                Column {
                    if (entry.summary.isNotBlank()) {
                        Text(text = entry.summary)
                    }

                    if (entry.value.isNotBlank()) {
                        Text(text = entry.value)
                    }

                    Text(
                        text = entry.breadcrumb,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onClick)
                    .padding(vertical = scaled(6.dp)),
        ) {
            Text(text = entry.title)
        }
    }
}

@Composable
private fun SettingsSectionList(
    isIconsVisible: Boolean,
    onSectionSelect: (SettingsSection) -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiCardGroups(modifier = modifier) {
        SETTINGS_SECTION_GROUPS.forEach { group ->
            TachiGroupBreak()

            group.forEach { entry ->
                SettingsSectionRow(
                    titleRes = entry.titleRes,
                    summaryRes = entry.summaryRes,
                    iconRes = entry.iconRes.takeIf { isIconsVisible },
                    onClick = { onSectionSelect(entry.section) },
                )
            }
        }
    }
}

@Preview
@Composable
private fun SettingsMainContentPreview() {
    TachiTheme(dynamicColor = false) {
        SettingsMainContent(state = SettingsUiState(), onEvent = {}, onSectionSelect = { _, _ -> }, onBack = {})
    }
}
