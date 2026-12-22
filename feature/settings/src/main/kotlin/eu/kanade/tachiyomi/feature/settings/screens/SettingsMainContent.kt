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
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalConfiguration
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
import eu.kanade.tachiyomi.core.ui.components.TACHI_GROUP_BREAK
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
import eu.kanade.tachiyomi.core.ui.components.TachiGroupBreak
import eu.kanade.tachiyomi.core.ui.components.tachiCardColor
import eu.kanade.tachiyomi.core.ui.components.tachiItemColors
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.SettingsLinks
import eu.kanade.tachiyomi.feature.settings.SettingsSection
import eu.kanade.tachiyomi.feature.settings.components.SettingsBackButton
import eu.kanade.tachiyomi.feature.settings.components.SettingsSectionRow
import eu.kanade.tachiyomi.feature.settings.state.SETTINGS_SECTION_GROUPS
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsSearchEntry
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import eu.kanade.tachiyomi.feature.settings.state.search
import eu.kanade.tachiyomi.feature.settings.state.settingsSearchIndex

private val SearchPillHeight = 56.dp

/**
 * J2K's main settings page: the sections in groups, and a search over every section and row. A hit opens its
 * section with the row's key, so the section can scroll to the row and flash it.
 */
@Composable
fun SettingsMainContent(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    onSectionSelect: (SettingsSection, String?) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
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
                onOpen = { entry -> onSectionSelect(entry.section, entry.key) },
                modifier = contentModifier(padding),
            )
        }
    } else {
        SettingsMainScaffold(
            onHelp = { uriHandler.openUri(SettingsLinks.HELP) },
            onBack = onBack,
            modifier = modifier,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsMainScaffold(
    onHelp: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (PaddingValues) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(text = stringResource(R.string.settings)) },
                navigationIcon = { SettingsBackButton(onBack = onBack) },
                actions = {
                    IconButton(onClick = onHelp, modifier = Modifier.heightIn(min = TachiTokens.TouchTarget)) {
                        Icon(
                            painter = painterResource(R.drawable.ic_help_outline_24dp),
                            contentDescription = stringResource(R.string.help),
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        content = content,
    )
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
                IconButton(onClick = { onEvent(SettingsEvent.SearchQueryChanged("")) }) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = stringResource(R.string.clear))
                }
            }
        },
    )
}

@Composable
private fun SettingsSearchResults(
    query: String,
    onOpen: (SettingsSearchEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val configuration = LocalConfiguration.current
    val resources = LocalResources.current
    val index = remember(configuration, resources) { settingsSearchIndex(resources) }
    val results = remember(index, query) { index.search(query) }

    if (query.isNotBlank() && results.isEmpty()) {
        Text(
            text = stringResource(R.string.no_results_found),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier.padding(LocalTachiSpacing.current.large),
        )

        return
    }

    LazyColumn(modifier = modifier) {
        items(items = results, key = { entry -> "${entry.section}/${entry.key.orEmpty()}" }) { entry ->
            ListItem(
                colors = tachiItemColors(),
                supportingContent = {
                    Column {
                        if (entry.summary.isNotBlank()) {
                            Text(text = entry.summary)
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

/** The pill under the title that opens the search over every row. */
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
                .padding(horizontal = LocalTachiSpacing.current.large),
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
