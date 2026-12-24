package eu.kanade.tachiyomi.feature.settings.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.TACHI_GROUP_BREAK
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
import eu.kanade.tachiyomi.core.ui.components.TachiGroupBreak
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.core.ui.components.tachiCardColor
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.SettingsLinks
import eu.kanade.tachiyomi.feature.settings.SettingsSection
import eu.kanade.tachiyomi.feature.settings.components.SettingsBackButton
import eu.kanade.tachiyomi.feature.settings.components.SettingsListItem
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

private val SearchPillHeight = 48.dp

/**
 * J2K's main settings page: the sections in groups, and a search over every section and row. A hit opens its
 * section with the row's key, so the section can scroll to the row and flash it. [advanced] holds the values of the
 * Advanced rows, and [otherEntries] reads the rows of the pages this module does not draw,
 * only while the search is open.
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
    BackHandler(enabled = state.isSearchOpen) { onEvent(SettingsEvent.SearchClosed) }

    val uriHandler = LocalUriHandler.current

    val contentModifier = { padding: PaddingValues -> Modifier.fillMaxSize().padding(padding) }

    if (state.isSearchOpen) {
        Scaffold(
            modifier = modifier,
            topBar = { SettingsSearchBar(query = state.searchQuery, onEvent = onEvent) },
        ) { padding ->
            SettingsSearchResults(
                query = state.searchQuery,
                index = rememberSearchIndex(state = state, advanced = advanced, otherEntries = otherEntries()),
                onOpen = { entry -> onSectionSelect(entry.section, entry.key) },
                modifier = contentModifier(padding),
            )
        }
    } else {
        SettingsScaffold(
            titleRes = R.string.settings,
            onBack = onBack,
            modifier = modifier,
            actions = { HelpButton(onClick = { uriHandler.openUri(SettingsLinks.HELP) }) },
        ) { padding ->
            SettingsSectionList(
                isIconsVisible = state.isSettingsIconsVisible,
                onSearch = { onEvent(SettingsEvent.SearchOpened) },
                onSectionSelect = { section -> onSectionSelect(section, null) },
                modifier = contentModifier(padding),
            )
        }
    }
}

@Composable
private fun HelpButton(onClick: () -> Unit) {
    TachiTooltip(label = stringResource(R.string.help)) {
        IconButton(onClick = onClick, modifier = Modifier.heightIn(min = TachiTokens.TouchTarget)) {
            Icon(
                painter = painterResource(R.drawable.ic_help_outline_24dp),
                contentDescription = stringResource(R.string.help),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsSearchBar(
    query: String,
    onEvent: (SettingsEvent) -> Unit,
) {
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(focusRequester) {
        // The field can take focus only once it is laid out.
        withFrameNanos {}
        focusRequester.requestFocus()
    }

    TopAppBar(
        title = {
            TextField(
                value = query,
                onValueChange = { onEvent(SettingsEvent.SearchQueryChanged(it)) },
                placeholder = { Text(text = stringResource(R.string.search_settings)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                colors =
                    TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                    ),
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
            )
        },
        navigationIcon = { SettingsBackButton(onBack = { onEvent(SettingsEvent.SearchClosed) }) },
        actions = {
            if (query.isNotEmpty()) {
                TachiTooltip(label = stringResource(R.string.clear)) {
                    IconButton(onClick = { onEvent(SettingsEvent.SearchQueryChanged("")) }) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = stringResource(R.string.clear))
                    }
                }
            }
        },
    )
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
    modifier: Modifier = Modifier,
) {
    val results = remember(index, query) { index.entries.search(query) }

    if (query.isNotBlank() && results.isEmpty()) {
        EmptyState(
            title = stringResource(R.string.no_results_found),
            modifier = modifier,
            icon = Icons.Default.Search,
        )

        return
    }

    LazyColumn(modifier = modifier) {
        items(items = results, key = { entry -> "${entry.section}/${entry.key.orEmpty()}" }) { entry ->
            SettingsListItem(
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
                        .heightIn(min = TachiTokens.TouchTarget)
                        .clickable(role = Role.Button) { onOpen(entry) },
            ) {
                Text(text = entry.title)
            }
        }
    }
}

@Composable
private fun SettingsSectionList(
    isIconsVisible: Boolean,
    onSearch: () -> Unit,
    onSectionSelect: (SettingsSection) -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiCardGroups(modifier = modifier.verticalScroll(rememberScrollState())) {
        SettingsSearchPill(onClick = onSearch)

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

@Composable
private fun SettingsSearchPill(onClick: () -> Unit) {
    val label = stringResource(R.string.search_settings)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.medium),
        modifier =
            Modifier
                .layoutId(TACHI_GROUP_BREAK)
                .fillMaxWidth()
                .clip(CircleShape)
                .background(tachiCardColor())
                .clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = SearchPillHeight)
                .padding(horizontal = TachiTokens.ListHorizontalMargin),
    ) {
        Icon(imageVector = Icons.Default.Search, contentDescription = null)
        Text(text = label, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Preview
@Composable
private fun SettingsMainContentPreview() {
    TachiTheme(dynamicColor = false) {
        SettingsMainContent(state = SettingsUiState(), onEvent = {}, onSectionSelect = { _, _ -> }, onBack = {})
    }
}
