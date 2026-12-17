package eu.kanade.tachiyomi.feature.manga.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterRow
import eu.kanade.tachiyomi.feature.manga.state.EntryEditEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState
import eu.kanade.tachiyomi.feature.manga.state.EntryViewModel
import eu.kanade.tachiyomi.feature.manga.state.WorkEditState

const val ENTRY_CHAPTERS_TAG = "entry_chapters"

private const val READ_ALPHA = 0.6f

@Composable
fun EntryScreen(
    viewModel: EntryViewModel,
    onChapterClick: (chapterPath: String, kind: MediaKind) -> Unit,
    onMigrate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LifecycleResumeEffect(Unit) {
        viewModel.onEvent(EntryEvent.Resumed)
        onPauseOrDispose {}
    }

    EntryContent(
        state = state,
        onChapterClick = { path -> onChapterClick(path, state.kind) },
        onMigrate = onMigrate,
        onEditEvent = viewModel::onEditEvent,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryContent(
    state: EntryUiState,
    onChapterClick: (chapterPath: String) -> Unit,
    onMigrate: () -> Unit,
    onEditEvent: (EntryEditEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            EntryTopBar(
                state = state,
                onEdit = { onEditEvent(EntryEditEvent.Opened) },
                onMigrate = onMigrate,
            )
        },
    ) { padding ->
        state.edit?.let { edit -> EntryEditDialog(edit = edit, onEditEvent = onEditEvent) }

        when {
            state.isLoading -> {
                Box(modifier = Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            state.isMissing -> {
                Text(
                    text = stringResource(R.string.entry_missing),
                    modifier = Modifier.padding(padding).padding(16.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }

            else -> {
                LazyColumn(modifier = Modifier.fillMaxSize().testTag(ENTRY_CHAPTERS_TAG), contentPadding = padding) {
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
                        ChapterItem(chapter = chapter, kind = state.kind, onClick = { onChapterClick(chapter.path) })
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EntryTopBar(
    state: EntryUiState,
    onEdit: () -> Unit,
    onMigrate: () -> Unit,
) {
    val isLoaded = !state.isLoading && !state.isMissing

    TopAppBar(
        title = { Text(state.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        actions = {
            if (isLoaded) {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.entry_edit))
                }
            }

            TextButton(onClick = onMigrate) {
                Text(stringResource(R.string.entry_migrate))
            }
        },
    )
}

@Composable
private fun ChapterItem(
    chapter: EntryChapterRow,
    kind: MediaKind,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress =
        when {
            chapter.isRead -> stringResource(R.string.entry_chapter_read)
            chapter.position == 0L -> null
            kind == MediaKind.MANGA -> stringResource(R.string.entry_chapter_page, chapter.position + 1)
            else -> stringResource(R.string.entry_chapter_started)
        }

    val color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (chapter.isRead) READ_ALPHA else 1f)

    ListItem(
        modifier = modifier.clickable(onClick = onClick),
        supportingContent = progress?.let { text -> { Text(text, color = color) } },
    ) {
        Text(chapter.title, color = color)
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
                    chapters =
                        listOf(
                            EntryChapterRow(path = "/3", title = "Chapter 3", isRead = false, position = 0),
                            EntryChapterRow(path = "/2", title = "Chapter 2", isRead = false, position = 4),
                            EntryChapterRow(path = "/1", title = "Chapter 1", isRead = true, position = 0),
                        ),
                ),
            onChapterClick = {},
            onMigrate = {},
            onEditEvent = {},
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
