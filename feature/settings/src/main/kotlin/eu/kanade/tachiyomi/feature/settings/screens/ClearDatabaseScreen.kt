package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.TachiExtendedFab
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiLoadingIndicator
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.core.ui.components.TachiTopBar
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.core.ui.components.tachiRowMotion
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.ClearDatabaseConfirmDialog
import eu.kanade.tachiyomi.feature.settings.components.ClearDatabaseMenu
import eu.kanade.tachiyomi.feature.settings.components.ClearDatabaseSourceRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsBackButton
import eu.kanade.tachiyomi.feature.settings.state.ClearDatabaseEvent
import eu.kanade.tachiyomi.feature.settings.state.ClearDatabaseSource
import eu.kanade.tachiyomi.feature.settings.state.ClearDatabaseUiState
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import eu.kanade.tachiyomi.core.ui.R as UiR

const val CLEAR_DATABASE_FAB_TAG = "clear_database_fab"
const val CLEAR_DATABASE_EMPTY_TAG = "clear_database_empty"

/** J2K's ClearDatabaseController: pick sources, then clear their non-library entries after a confirmation. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClearDatabaseScreen(
    state: ClearDatabaseUiState,
    onEvent: (ClearDatabaseEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbars = remember { SnackbarHostState() }
    val resources = LocalResources.current
    val currentOnEvent by rememberUpdatedState(onEvent)

    LaunchedEffect(state.isCompleted) {
        if (state.isCompleted) {
            currentOnEvent(ClearDatabaseEvent.CompletedShown)
            withContext(NonCancellable) {
                snackbars.showSnackbar(resources.getString(R.string.clear_database_completed))
            }
        }
    }

    TachiScaffold(
        modifier = modifier,
        topBar = {
            TachiTopBar(
                title = {
                    Text(
                        text = stringResource(R.string.clear_database),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = { SettingsBackButton(onBack = onBack) },
                actions = { ClearDatabaseActions(state = state, onEvent = onEvent) },
            )
        },
        floatingActionButton = { ClearDatabaseFab(state = state, onEvent = onEvent) },
        snackbarHost = { TachiSnackbarHost(snackbars) },
    ) { padding ->
        ClearDatabaseBody(state = state, onEvent = onEvent, padding = padding)
    }

    if (state.isConfirmVisible) {
        ClearDatabaseConfirmDialog(
            sourceCount = state.selected.size,
            isKeepingRead = state.isKeepingRead,
            onEvent = onEvent,
        )
    }
}

@Composable
private fun ClearDatabaseActions(
    state: ClearDatabaseUiState,
    onEvent: (ClearDatabaseEvent) -> Unit,
) {
    if (state.sources.isEmpty()) return

    Row {
        TachiTooltip(label = stringResource(UiR.string.ui_select_all)) {
            TachiIconButton(
                onClick = { onEvent(ClearDatabaseEvent.SelectAll) },
                modifier = Modifier.size(TachiTokens.TouchTarget),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_select_all_24dp),
                    contentDescription = stringResource(UiR.string.ui_select_all),
                )
            }
        }

        TachiTooltip(label = stringResource(R.string.clear_database_select_inverse)) {
            TachiIconButton(
                onClick = { onEvent(ClearDatabaseEvent.SelectInverse) },
                modifier = Modifier.size(TachiTokens.TouchTarget),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_flip_to_back_24dp),
                    contentDescription = stringResource(R.string.clear_database_select_inverse),
                )
            }
        }

        ClearDatabaseMenu(state = state, onEvent = onEvent) { onOpen ->
            TachiTooltip(label = stringResource(UiR.string.ui_more_options)) {
                TachiIconButton(onClick = onOpen, modifier = Modifier.size(TachiTokens.TouchTarget)) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(UiR.string.ui_more_options),
                    )
                }
            }
        }
    }
}

@Composable
private fun ClearDatabaseFab(
    state: ClearDatabaseUiState,
    onEvent: (ClearDatabaseEvent) -> Unit,
) {
    if (state.selected.isEmpty()) return

    val label = stringResource(UiR.string.ui_clear)

    TachiExtendedFab(
        expanded = true,
        onClick = { onEvent(ClearDatabaseEvent.ClearRequested) },
        label = label,
        description = label,
        modifier = Modifier.testTag(CLEAR_DATABASE_FAB_TAG),
        icon = { Icon(imageVector = Icons.Default.Delete, contentDescription = null) },
    )
}

@Composable
private fun ClearDatabaseBody(
    state: ClearDatabaseUiState,
    onEvent: (ClearDatabaseEvent) -> Unit,
    padding: PaddingValues,
) {
    when {
        state.isLoading || state.isClearing -> {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                TachiLoadingIndicator()
            }
        }

        state.sources.isEmpty() -> {
            ClearDatabaseEmpty(modifier = Modifier.fillMaxSize().padding(padding))
        }

        else -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                // Room under the last row for the FAB, as J2K pads the list while a source is selected.
                contentPadding =
                    PaddingValues(
                        top = padding.calculateTopPadding(),
                        bottom = padding.calculateBottomPadding() + FAB_CLEARANCE,
                    ),
            ) {
                itemsIndexed(items = state.sources, key = { _, source -> source.id }) { index, source ->
                    ClearDatabaseSourceRow(
                        source = source,
                        isSelected = source.id in state.selected,
                        onToggle = { onEvent(ClearDatabaseEvent.Toggle(source.id)) },
                        modifier =
                            tachiRowMotion()
                                .tachiCardRow(isFirst = index == 0, isLast = index == state.sources.lastIndex),
                    )
                }
            }
        }
    }
}

@Composable
private fun ClearDatabaseEmpty(modifier: Modifier = Modifier) {
    // The column centres the state in the screen; EmptyState itself only takes the width.
    Column(modifier = modifier.testTag(CLEAR_DATABASE_EMPTY_TAG), verticalArrangement = Arrangement.Center) {
        EmptyState(
            title = stringResource(R.string.database_clean),
            icon = ImageVector.vectorResource(R.drawable.ic_library_outline_24dp),
        )
    }
}

private val FAB_CLEARANCE = 88.dp

@Preview
@Composable
private fun ClearDatabasePreview() {
    TachiTheme(dynamicColor = false) {
        ClearDatabaseScreen(
            state =
                ClearDatabaseUiState(
                    isLoading = false,
                    sources =
                        listOf(
                            ClearDatabaseSource(id = 1L, name = "MangaDex", works = 42L, isInstalled = true),
                            ClearDatabaseSource(id = 2L, name = "2", works = 3L, isInstalled = false),
                        ),
                    selected = setOf(2L),
                ),
            onEvent = {},
            onBack = {},
        )
    }
}
