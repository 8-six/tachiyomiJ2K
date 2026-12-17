package eu.kanade.tachiyomi.feature.manga.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterRow
import eu.kanade.tachiyomi.feature.manga.state.EntryEditEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryLink
import eu.kanade.tachiyomi.feature.manga.state.EntryListEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryMessage
import eu.kanade.tachiyomi.feature.manga.state.EntryReadingTarget
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState
import eu.kanade.tachiyomi.feature.manga.state.EntryViewModel
import eu.kanade.tachiyomi.feature.manga.state.EntryWorkEvent
import eu.kanade.tachiyomi.feature.manga.state.WorkEditState

const val ENTRY_CHAPTERS_TAG = "entry_chapters"
const val ENTRY_READ_BUTTON_TAG = "entry_read_button"

@Composable
fun EntryScreen(
    viewModel: EntryViewModel,
    onChapterClick: (chapterPath: String, kind: MediaKind) -> Unit,
    onMigrate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val kind = state.kind

    LifecycleResumeEffect(Unit) {
        viewModel.onEvent(EntryEvent.Resumed)
        onPauseOrDispose {}
    }

    EntryContent(
        state = state,
        actions =
            remember(viewModel, kind, onChapterClick, onMigrate) {
                EntryActions(
                    onChapterClick = { path -> onChapterClick(path, kind) },
                    onMigrate = onMigrate,
                    onEditEvent = viewModel::onEditEvent,
                    onWorkEvent = viewModel::onWorkEvent,
                    onChapterEvent = viewModel::onChapterEvent,
                    onListEvent = viewModel::onListEvent,
                )
            },
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryContent(
    state: EntryUiState,
    actions: EntryActions,
    modifier: Modifier = Modifier,
) {
    val snackbar = remember { SnackbarHostState() }
    var isListSheetOpen by rememberSaveable { mutableStateOf(false) }
    var isScanlatorDialogOpen by rememberSaveable { mutableStateOf(false) }

    EntryMessageEffect(message = state.message, host = snackbar, onWorkEvent = actions.onWorkEvent)
    EntryLinkEffect(link = state.link, onWorkEvent = actions.onWorkEvent)

    Scaffold(
        modifier = modifier,
        topBar = {
            EntryTopBar(
                state = state,
                actions = actions,
                onFilter = { isListSheetOpen = true },
                onScanlators = { isScanlatorDialogOpen = true },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            state.readingTarget?.let { target ->
                ReadButton(target = target, onClick = { actions.onChapterClick(target.chapterPath) })
            }
        },
    ) { padding ->
        EntryDialogs(state = state, actions = actions)

        if (isListSheetOpen) {
            EntryListSheet(
                settings = state.listSettings,
                hasScanlators = state.scanlators.order.size > 1,
                onEvent = actions.onListEvent,
                onScanlators = {
                    isListSheetOpen = false
                    isScanlatorDialogOpen = true
                },
                onDismiss = { isListSheetOpen = false },
            )
        }

        if (isScanlatorDialogOpen) {
            EntryScanlatorDialog(
                scanlators = state.scanlators,
                onSave = { edit ->
                    isScanlatorDialogOpen = false
                    actions.onListEvent(EntryListEvent.ScanlatorsSaved(edit))
                },
                onDismiss = { isScanlatorDialogOpen = false },
            )
        }

        EntryBody(state = state, actions = actions, modifier = Modifier.padding(padding))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EntryBody(
    state: EntryUiState,
    actions: EntryActions,
    modifier: Modifier = Modifier,
) {
    when {
        state.isLoading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        state.isMissing -> {
            Text(
                text = stringResource(R.string.entry_missing),
                modifier = modifier.padding(16.dp),
                style = MaterialTheme.typography.bodyLarge,
            )
        }

        else -> {
            PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = { actions.onWorkEvent(EntryWorkEvent.Refreshed) },
                modifier = modifier.fillMaxSize(),
            ) {
                ChapterList(
                    state = state,
                    onChapterClick = actions.onChapterClick,
                    onChapterEvent = actions.onChapterEvent,
                )
            }
        }
    }
}

// The dialogs the view model opens: the editor, and the category pick when adding asks for one.
@Composable
private fun EntryDialogs(
    state: EntryUiState,
    actions: EntryActions,
) {
    state.edit?.let { edit -> EntryEditDialog(edit = edit, onEditEvent = actions.onEditEvent) }

    state.categoryPick?.let { pick ->
        EntryCategoryDialog(
            pick = pick,
            onPick = { names -> actions.onWorkEvent(EntryWorkEvent.CategoriesPicked(names)) },
            onDismiss = { actions.onWorkEvent(EntryWorkEvent.CategoryPickDismissed) },
        )
    }
}

@Composable
private fun ChapterList(
    state: EntryUiState,
    onChapterClick: (chapterPath: String) -> Unit,
    onChapterEvent: (EntryChapterEvent) -> Unit,
) {
    LazyColumn(modifier = Modifier.fillMaxSize().testTag(ENTRY_CHAPTERS_TAG)) {
        if (state.chapters.isEmpty()) {
            item(key = "empty") {
                Text(
                    text = stringResource(R.string.entry_no_chapters),
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }

        items(state.chapters, key = { it.path }) { chapter ->
            ChapterItem(
                chapter = chapter,
                kind = state.kind,
                isTitleHidden = state.listSettings.shown.isTitleHidden,
                onClick = { onChapterClick(chapter.path) },
                onEvent = onChapterEvent,
            )
        }
    }
}

// J2K's button says "Start reading" before any progress, then names the chapter it continues.
@Composable
private fun ReadButton(
    target: EntryReadingTarget,
    onClick: () -> Unit,
) {
    val label =
        when {
            target.isFirst -> stringResource(R.string.entry_start_reading)
            target.number == null -> stringResource(R.string.entry_continue_reading)
            target.isResume -> stringResource(R.string.entry_continue_chapter, target.number)
            else -> stringResource(R.string.entry_read_chapter, target.number)
        }

    ExtendedFloatingActionButton(
        onClick = onClick,
        icon = { Icon(Icons.Filled.PlayArrow, contentDescription = null) },
        text = { Text(label) },
        modifier = Modifier.testTag(ENTRY_READ_BUTTON_TAG),
    )
}

@Composable
private fun EntryMessageEffect(
    message: EntryMessage?,
    host: SnackbarHostState,
    onWorkEvent: (EntryWorkEvent) -> Unit,
) {
    val text = message?.let { shown -> messageText(shown) }
    val undo = stringResource(R.string.entry_undo)
    val report by rememberUpdatedState(onWorkEvent)

    LaunchedEffect(message) {
        if (message != null && text != null) {
            val isRemoval = message == EntryMessage.RemovedFromLibrary
            val result =
                host.showSnackbar(
                    message = text,
                    actionLabel = undo.takeIf { isRemoval },
                    duration = SnackbarDuration.Short,
                )

            if (result == SnackbarResult.ActionPerformed && isRemoval) report(EntryWorkEvent.RemovalUndone)
            report(EntryWorkEvent.MessageShown)
        }
    }
}

@Composable
@ReadOnlyComposable
private fun messageText(message: EntryMessage): String =
    when (message) {
        is EntryMessage.RefreshFailed -> {
            message.reason?.let { reason -> stringResource(R.string.entry_refresh_failed_reason, reason) }
                ?: stringResource(R.string.entry_refresh_failed)
        }

        EntryMessage.SourceUnavailable -> {
            stringResource(R.string.entry_source_unavailable)
        }

        EntryMessage.LinkUnavailable -> {
            stringResource(R.string.entry_link_unavailable)
        }

        EntryMessage.RemovedFromLibrary -> {
            stringResource(R.string.entry_removed_from_library)
        }
    }

// Share goes through the system sheet; open uses the browser the user picked as default.
@Composable
private fun EntryLinkEffect(
    link: EntryLink?,
    onWorkEvent: (EntryWorkEvent) -> Unit,
) {
    val context = LocalContext.current
    val report by rememberUpdatedState(onWorkEvent)

    DisposableEffect(link) {
        if (link != null) {
            val intent =
                if (link.isShare) {
                    Intent.createChooser(
                        Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, link.url),
                        null,
                    )
                } else {
                    Intent(Intent.ACTION_VIEW, link.url.toUri())
                }

            try {
                context.startActivity(intent)
            } catch (_: ActivityNotFoundException) {
                // No app can take the link; nothing else to offer.
            }

            report(EntryWorkEvent.LinkHandled)
        }

        onDispose {}
    }
}

@Preview
@Composable
private fun EntryContentPreview() {
    TachiTheme(dynamicColor = false) {
        EntryContent(
            state =
                EntryUiState(
                    isLoading = false,
                    title = "Blue Period",
                    isFavorite = true,
                    chapters =
                        listOf(
                            EntryChapterRow(path = "/3", title = "Chapter 3", isRead = false, position = 0),
                            EntryChapterRow(path = "/2", title = "Chapter 2", isRead = false, position = 4),
                            EntryChapterRow(path = "/1", title = "Chapter 1", isRead = true, position = 0),
                        ),
                    readingTarget = EntryReadingTarget(chapterPath = "/2", number = "2", isResume = true),
                ),
            actions = EntryActions(),
        )
    }
}

@Composable
private fun EntryEditDialog(
    edit: WorkEditState,
    onEditEvent: (EntryEditEvent) -> Unit,
) {
    val coverPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            uri?.let { picked -> onEditEvent(EntryEditEvent.CoverPicked(picked.toString())) }
        }

    EditWorkDialog(
        state = edit,
        onPickCover = {
            coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onEvent = onEditEvent,
        modifier = Modifier.testTag(EDIT_WORK_DIALOG_TAG),
    )
}
