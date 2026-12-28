package eu.kanade.tachiyomi.feature.extensions.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.DelayedLoadingState
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.ErrorState
import eu.kanade.tachiyomi.core.ui.components.TachiButton
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiLinearProgress
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiSectionTitle
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.core.ui.components.TachiTopBar
import eu.kanade.tachiyomi.core.ui.components.rememberLinkHandler
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.core.ui.components.tachiRowMotion
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.feature.extensions.components.RepoRow
import eu.kanade.tachiyomi.feature.extensions.overlays.RepoDeleteDialog
import eu.kanade.tachiyomi.feature.extensions.overlays.RepoEditDialog
import eu.kanade.tachiyomi.feature.extensions.overlays.RepoHelpDialog
import eu.kanade.tachiyomi.feature.extensions.state.RepoKind
import eu.kanade.tachiyomi.feature.extensions.state.ReposEvent
import eu.kanade.tachiyomi.feature.extensions.state.ReposMessage
import eu.kanade.tachiyomi.feature.extensions.state.ReposUiState
import eu.kanade.tachiyomi.feature.extensions.state.ReposViewModel
import eu.kanade.tachiyomi.core.ui.R as UiR

const val REPOS_LIST_TAG = "repos_list"
const val REPO_ADD_TAG = "repo_add"

private val AddButtonHeight = 56.dp

@Composable
fun ReposScreen(
    viewModel: ReposViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    addUrl: String? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var isAddRequested by rememberSaveable { mutableStateOf(false) }

    SideEffect(addUrl) {
        if (addUrl != null && !isAddRequested) {
            isAddRequested = true
            viewModel.onEvent(ReposEvent.AddClicked(addUrl))
        }
    }

    ReposContent(state = state, onEvent = viewModel::onEvent, onBack = onBack, modifier = modifier)
}

@Composable
fun ReposContent(
    state: ReposUiState,
    onEvent: (ReposEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbar = remember { SnackbarHostState() }

    state.message?.let { message -> ReposMessageEffect(message = message, host = snackbar, onEvent = onEvent) }

    TachiScaffold(
        modifier = modifier,
        topBar = { ReposTopBar(state = state, onBack = onBack) },
        bottomBar = { if (!state.isLoading && !state.isFailed) AddStoreButton(onEvent = onEvent) },
        snackbarHost = { TachiSnackbarHost(snackbar) },
    ) { padding ->
        ReposBody(state = state, onEvent = onEvent, contentPadding = padding)
    }

    ReposDialogs(state = state, onEvent = onEvent)
}

@Composable
internal fun ReposBody(
    state: ReposUiState,
    onEvent: (ReposEvent) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    when {
        state.isLoading -> {
            DelayedLoadingState(modifier = modifier.fillMaxSize().padding(contentPadding))
        }

        state.isFailed -> {
            ErrorState(
                title = stringResource(R.string.repos_failed),
                onRetry = { onEvent(ReposEvent.Retried) },
                modifier = modifier.fillMaxSize().padding(contentPadding),
            )
        }

        else -> {
            ReposList(state = state, onEvent = onEvent, contentPadding = contentPadding, modifier = modifier)
        }
    }
}

@Composable
internal fun ReposDialogs(
    state: ReposUiState,
    onEvent: (ReposEvent) -> Unit,
) {
    state.editor?.let { editor -> RepoEditDialog(editor = editor, onEvent = onEvent) }
    state.removing?.let { repo -> RepoDeleteDialog(repo = repo, onEvent = onEvent) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReposTopBar(
    state: ReposUiState,
    onBack: () -> Unit,
) {
    var isShowingHelp by rememberSaveable { mutableStateOf(false) }

    Column {
        TachiTopBar(
            title = stringResource(R.string.repos_title),
            navigationIcon = {
                TachiIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(UiR.string.ui_back),
                    onClick = onBack,
                )
            },
            actions = {
                TachiIconButton(
                    icon = Icons.Outlined.Info,
                    contentDescription = stringResource(R.string.repos_help),
                    onClick = { isShowingHelp = true },
                )
            },
        )

        if (state.isRefreshing) {
            TachiLinearProgress(modifier = Modifier.fillMaxWidth())
        }
    }

    if (isShowingHelp) RepoHelpDialog(onDismiss = { isShowingHelp = false })
}

@Composable
private fun AddStoreButton(onEvent: (ReposEvent) -> Unit) {
    TachiButton(
        text = stringResource(R.string.repos_add),
        icon = Icons.Default.Add,
        onClick = { onEvent(ReposEvent.AddClicked()) },
        modifier =
            Modifier
                .navigationBarsPadding()
                .padding(horizontal = TachiTokens.CardMargin, vertical = scaled(8.dp))
                .fillMaxWidth()
                .heightIn(min = AddButtonHeight)
                .testTag(REPO_ADD_TAG),
    )
}

@Composable
private fun ReposList(
    state: ReposUiState,
    onEvent: (ReposEvent) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val uriHandler = rememberLinkHandler()
    val open: (String) -> Unit = { url -> uriHandler.openUri(url) }

    LazyColumn(
        contentPadding = contentPadding,
        modifier = modifier.fillMaxSize().testTag(REPOS_LIST_TAG),
    ) {
        if (state.repos.isEmpty()) {
            item(key = "empty", contentType = "empty") {
                EmptyState(
                    title = stringResource(R.string.repos_empty),
                    icon = ImageVector.vectorResource(R.drawable.ic_store_24dp),
                    modifier = Modifier.fillParentMaxHeight(),
                )
            }
        }

        state.groups.forEach { (kind, repos) ->
            item(key = kind.name, contentType = "title") {
                TachiSectionTitle(title = stringResource(kind.label()), modifier = tachiRowMotion())
            }

            itemsIndexed(items = repos, key = { _, repo -> "${repo.kind}/${repo.url}" }) { index, repo ->
                RepoRow(
                    repo = repo,
                    onEvent = onEvent,
                    onOpen = open,
                    modifier =
                        tachiRowMotion().tachiCardRow(isFirst = index == 0, isLast = index == repos.lastIndex),
                )
            }
        }
    }
}

internal fun RepoKind.label(): Int =
    when (this) {
        RepoKind.EXTENSION -> R.string.extensions_kind_manga
        RepoKind.PLUGIN -> R.string.extensions_kind_novel
    }

@Composable
internal fun ReposMessageEffect(
    message: ReposMessage,
    host: SnackbarHostState,
    onEvent: (ReposEvent) -> Unit,
) {
    val resources = LocalResources.current
    val latestOnEvent by rememberUpdatedState(onEvent)

    LaunchedEffect(message) {
        when (message) {
            is ReposMessage.Removed -> {
                val result =
                    host.showSnackbar(
                        message = resources.getString(R.string.repos_deleted),
                        actionLabel = resources.getString(UiR.string.ui_undo),
                        duration = SnackbarDuration.Long,
                    )

                latestOnEvent(ReposEvent.MessageShown)

                if (result == SnackbarResult.ActionPerformed) latestOnEvent(ReposEvent.RemoveUndone(message.repo))
            }

            ReposMessage.ChangeFailed -> {
                host.showSnackbar(message = resources.getString(R.string.repos_change_failed))
                latestOnEvent(ReposEvent.MessageShown)
            }
        }
    }
}
