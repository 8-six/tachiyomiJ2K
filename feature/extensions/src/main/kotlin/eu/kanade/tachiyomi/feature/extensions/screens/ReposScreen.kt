package eu.kanade.tachiyomi.feature.extensions.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.DelayedLoadingState
import eu.kanade.tachiyomi.core.ui.components.ErrorState
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiPrimaryTabs
import eu.kanade.tachiyomi.core.ui.components.TachiTab
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.feature.extensions.components.RepoAddRow
import eu.kanade.tachiyomi.feature.extensions.components.RepoRow
import eu.kanade.tachiyomi.feature.extensions.overlays.RepoDeleteDialog
import eu.kanade.tachiyomi.feature.extensions.overlays.RepoEditDialog
import eu.kanade.tachiyomi.feature.extensions.state.RepoKind
import eu.kanade.tachiyomi.feature.extensions.state.ReposEvent
import eu.kanade.tachiyomi.feature.extensions.state.ReposMessage
import eu.kanade.tachiyomi.feature.extensions.state.ReposUiState
import eu.kanade.tachiyomi.feature.extensions.state.ReposViewModel

const val REPOS_LIST_TAG = "repos_list"

private val GroupGap = 2.dp
private val OuterCorner = 16.dp
private val InnerCorner = 4.dp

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

    Scaffold(
        modifier = modifier,
        topBar = { ReposTopBar(state = state, onEvent = onEvent, onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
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
                retryLabel = stringResource(R.string.extensions_retry),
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
    onEvent: (ReposEvent) -> Unit,
    onBack: () -> Unit,
) {
    val kinds = RepoKind.entries
    val tabs =
        listOf(
            TachiTab(title = stringResource(R.string.repos_tab_extensions)),
            TachiTab(title = stringResource(R.string.repos_tab_plugins)),
        )

    Column {
        TopAppBar(
            title = { Text(text = stringResource(R.string.repos_title)) },
            navigationIcon = {
                TachiIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.extensions_back),
                    onClick = onBack,
                )
            },
        )

        TachiPrimaryTabs(
            tabs = tabs,
            selectedIndex = kinds.indexOf(state.kind),
            onSelect = { index -> onEvent(ReposEvent.KindPicked(kinds[index])) },
        )

        if (state.isRefreshing) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun ReposList(
    state: ReposUiState,
    onEvent: (ReposEvent) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current
    val shown = state.shown
    val count = shown.size + 1
    val open: (String) -> Unit = { url ->
        try {
            uriHandler.openUri(url)
        } catch (_: IllegalArgumentException) {
            // No app can open the link, and J2K shows nothing then either.
        }
    }

    LazyColumn(
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(GroupGap),
        modifier = modifier.fillMaxSize().testTag(REPOS_LIST_TAG),
    ) {
        item(key = "info", contentType = "info") { ReposNote(kind = state.kind) }

        item(key = "add/${state.kind}", contentType = "add") {
            GroupedItem(shape = groupShape(index = 0, count = count)) {
                RepoAddRow(kind = state.kind, onClick = { onEvent(ReposEvent.AddClicked()) })
            }
        }

        if (shown.isEmpty()) {
            item(key = "empty/${state.kind}", contentType = "empty") { ReposEmpty(kind = state.kind) }
        }

        itemsIndexed(items = shown, key = { _, repo -> "${repo.kind}/${repo.url}" }) { index, repo ->
            GroupedItem(shape = groupShape(index = index + 1, count = count), modifier = Modifier.animateItem()) {
                RepoRow(
                    repo = repo,
                    onClick = { onEvent(ReposEvent.EditClicked(repo)) },
                    onToggle = { onEvent(ReposEvent.EnabledToggled(repo)) },
                    onOpen = open,
                )
            }
        }
    }
}

// J2K's note above the list.
@Composable
private fun ReposNote(kind: RepoKind) {
    val note = if (kind == RepoKind.PLUGIN) R.string.repos_info_plugins else R.string.repos_info_extensions

    Text(
        text = stringResource(note),
        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = TachiTokens.ListHorizontalMargin, vertical = 12.dp),
    )
}

@Composable
private fun ReposEmpty(kind: RepoKind) {
    val text = if (kind == RepoKind.PLUGIN) R.string.repos_empty_plugins else R.string.repos_empty

    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = TachiTokens.ListHorizontalMargin, vertical = 24.dp),
    )
}

// The 8-six J2K fork shows the stores as one Material 3 grouped list, like Edit categories.
@Composable
private fun GroupedItem(
    shape: Shape,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth().padding(horizontal = TachiTokens.ListHorizontalMargin),
        content = content,
    )
}

private fun groupShape(
    index: Int,
    count: Int,
): Shape {
    val top = if (index == 0) OuterCorner else InnerCorner
    val bottom = if (index == count - 1) OuterCorner else InnerCorner

    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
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
                        actionLabel = resources.getString(R.string.repos_undo),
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
