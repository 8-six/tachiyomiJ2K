package eu.kanade.tachiyomi.feature.migration.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.data.migration.MigrationLibraryWork
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiLoadingIndicator
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiTopBar
import eu.kanade.tachiyomi.core.ui.components.rememberLinkHandler
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.components.MigrationSourceItem
import eu.kanade.tachiyomi.feature.migration.components.MigrationWorkItem
import eu.kanade.tachiyomi.feature.migration.overlays.MigrationSortMenu
import eu.kanade.tachiyomi.feature.migration.state.MigrationSourceGroup
import eu.kanade.tachiyomi.feature.migration.state.MigrationSourcesEvent
import eu.kanade.tachiyomi.feature.migration.state.MigrationSourcesUiState
import eu.kanade.tachiyomi.feature.migration.state.MigrationSourcesViewModel

const val MIGRATION_SOURCES_LIST_TAG = "migration_sources_list"
const val MIGRATION_WORKS_LIST_TAG = "migration_works_list"

// J2K BrowseController.HELP_URL.
internal const val MIGRATION_GUIDE_URL = "https://mihon.app/docs/guides/source-migration"

/**
 * J2K's migration tab of Browse. [onMigrate] gets one work, or every work of a source from its "All" button. With
 * [isEmbedded] it is a page of the Browse sheet: no window insets, and no back arrow or title until a source is open.
 */
@Composable
fun MigrationSourcesScreen(
    viewModel: MigrationSourcesViewModel,
    onBack: () -> Unit,
    onMigrate: (List<WorkKey>) -> Unit,
    modifier: Modifier = Modifier,
    isEmbedded: Boolean = false,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // The screen leaves composition while a migration runs over it, so this reloads the counts on return.
    LaunchedEffect(viewModel) { viewModel.refresh() }

    MigrationSourcesContent(
        state = state,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        onMigrate = onMigrate,
        modifier = modifier,
        isEmbedded = isEmbedded,
    )
}

@Suppress("LongParameterList") // The state, its events, the two ways out and where it is drawn.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MigrationSourcesContent(
    state: MigrationSourcesUiState,
    onEvent: (MigrationSourcesEvent) -> Unit,
    onBack: () -> Unit,
    onMigrate: (List<WorkKey>) -> Unit,
    modifier: Modifier = Modifier,
    isEmbedded: Boolean = false,
) {
    val selected = state.selectedSource
    val back = { if (selected != null) onEvent(MigrationSourcesEvent.SourceClosed) else onBack() }
    val scroll = TopAppBarDefaults.pinnedScrollBehavior()

    BackHandler(enabled = selected != null) { back() }

    TachiScaffold(
        modifier = modifier.nestedScroll(scroll.nestedScrollConnection),
        contentWindowInsets = if (isEmbedded) WindowInsets(0) else ScaffoldDefaults.contentWindowInsets,
        // In the sheet the page lies on the sheet's own colour.
        containerColor = if (isEmbedded) Color.Transparent else MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onSurface,
        topBar = {
            MigrationSourcesTopBar(
                state = state,
                onEvent = onEvent,
                onBack = back,
                isEmbedded = isEmbedded,
                scrollBehavior = scroll,
            )
        },
    ) { padding ->
        MigrationSourcesBody(state = state, onEvent = onEvent, onMigrate = onMigrate, contentPadding = padding)
    }
}

// In the sheet the tab already names the page, so the bar only holds the sort menu until a source is open.
@Suppress("LongParameterList") // The state, its events, the back action and the two ways the bar is drawn.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MigrationSourcesTopBar(
    state: MigrationSourcesUiState,
    onEvent: (MigrationSourcesEvent) -> Unit,
    onBack: () -> Unit,
    isEmbedded: Boolean,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val selected = state.selectedSource
    val isTitled = selected != null || !isEmbedded
    val uriHandler = rememberLinkHandler()

    TachiTopBar(
        windowInsets = if (isEmbedded) WindowInsets(0) else TopAppBarDefaults.windowInsets,
        isTransparent = isEmbedded,
        title = {
            if (isTitled) Text(selected?.displayName ?: stringResource(R.string.migration_sources_title))
        },
        navigationIcon = {
            if (isTitled) {
                TachiIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.migration_back),
                    onClick = onBack,
                )
            }
        },
        actions = {
            TachiIconButton(
                icon = ImageVector.vectorResource(R.drawable.ic_help_24dp),
                contentDescription = stringResource(R.string.migration_guide),
                onClick = { uriHandler.openUri(MIGRATION_GUIDE_URL) },
            )

            if (selected == null && state.sources.isNotEmpty()) {
                MigrationSortMenu(order = state.order, onSelect = { order ->
                    onEvent(MigrationSourcesEvent.OrderSelected(order))
                })
            }
        },
        scrollBehavior = scrollBehavior,
    )
}

@Composable
private fun MigrationSourcesBody(
    state: MigrationSourcesUiState,
    onEvent: (MigrationSourcesEvent) -> Unit,
    onMigrate: (List<WorkKey>) -> Unit,
    contentPadding: PaddingValues,
) {
    val enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec())
    val exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec())

    AnimatedContent(
        targetState = state.selectedSource,
        transitionSpec = { enter togetherWith exit },
        contentKey = { group -> group?.sourceId },
        label = "migration_sources",
    ) { group ->
        when {
            state.isLoading -> {
                Box(modifier = Modifier.padding(contentPadding).fillMaxSize(), contentAlignment = Alignment.Center) {
                    TachiLoadingIndicator()
                }
            }

            group != null -> {
                WorkList(group = group, onMigrate = onMigrate, contentPadding = contentPadding)
            }

            state.sources.isEmpty() -> {
                Box(modifier = Modifier.padding(contentPadding).fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyState(title = stringResource(R.string.migration_sources_empty))
                }
            }

            else -> {
                SourceList(state = state, onEvent = onEvent, onMigrate = onMigrate, contentPadding = contentPadding)
            }
        }
    }
}

@Composable
private fun SourceList(
    state: MigrationSourcesUiState,
    onEvent: (MigrationSourcesEvent) -> Unit,
    onMigrate: (List<WorkKey>) -> Unit,
    contentPadding: PaddingValues,
) {
    LazyColumn(
        contentPadding = contentPadding,
        modifier = Modifier.fillMaxSize().testTag(MIGRATION_SOURCES_LIST_TAG),
    ) {
        itemsIndexed(items = state.sources, key = { _, group -> group.sourceId }) { index, group ->
            MigrationSourceItem(
                group = group,
                iconUrl = state.icons[group.sourceId],
                onClick = { onEvent(MigrationSourcesEvent.SourceClicked(group.sourceId)) },
                onAllClick = { onMigrate(group.works.map(MigrationLibraryWork::key)) },
                modifier =
                    Modifier
                        .animateItem()
                        .tachiCardRow(isFirst = index == 0, isLast = index == state.sources.lastIndex),
            )
        }
    }
}

@Composable
private fun WorkList(
    group: MigrationSourceGroup,
    onMigrate: (List<WorkKey>) -> Unit,
    contentPadding: PaddingValues,
) {
    LazyColumn(
        contentPadding = contentPadding,
        modifier = Modifier.fillMaxSize().testTag(MIGRATION_WORKS_LIST_TAG),
    ) {
        itemsIndexed(items = group.works, key = { _, work -> work.key.path }) { index, work ->
            MigrationWorkItem(
                work = work,
                onClick = { onMigrate(listOf(work.key)) },
                modifier = Modifier.tachiCardRow(isFirst = index == 0, isLast = index == group.works.lastIndex),
            )
        }
    }
}

@Preview
@Composable
private fun MigrationSourcesContentPreview() {
    TachiTheme(dynamicColor = false) {
        MigrationSourcesContent(
            state =
                MigrationSourcesUiState(
                    isLoading = false,
                    sources =
                        listOf(
                            MigrationSourceGroup(
                                sourceId = 1L,
                                name = "MangaDex",
                                language = "en",
                                works =
                                    listOf(
                                        MigrationLibraryWork(
                                            key = WorkKey(sourceId = 1L, path = "/a"),
                                            title = "Frieren",
                                            kind = MediaKind.MANGA,
                                            sourceName = "MangaDex",
                                        ),
                                    ),
                            ),
                        ),
                ),
            onEvent = {},
            onBack = {},
            onMigrate = {},
        )
    }
}
