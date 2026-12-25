package eu.kanade.tachiyomi.feature.reader.novel.screens

import android.content.ClipData
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.novel.highlight.NovelHighlightColor
import eu.kanade.tachiyomi.core.ui.components.launchPicker
import eu.kanade.tachiyomi.feature.reader.novel.R
import eu.kanade.tachiyomi.feature.reader.novel.components.NovelSearchBar
import eu.kanade.tachiyomi.feature.reader.novel.components.NovelSelectionBar
import eu.kanade.tachiyomi.feature.reader.novel.overlays.NovelHighlightEditor
import eu.kanade.tachiyomi.feature.reader.novel.overlays.NovelHighlightsSheet
import eu.kanade.tachiyomi.feature.reader.novel.overlays.NovelImageOutcomeEffect
import eu.kanade.tachiyomi.feature.reader.novel.overlays.NovelPopupLayer
import eu.kanade.tachiyomi.feature.reader.novel.overlays.toReaderItem
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelHighlightDraft
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderToolEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderUiState
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelToolSheet
import eu.kanade.tachiyomi.feature.reader.novel.state.highlightsFileName
import eu.kanade.tachiyomi.feature.reader.novel.state.highlightsMarkdown
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderChaptersSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MARKDOWN_MIME = "text/markdown"

/** The search bar, the selection tools, the highlight editor and the highlight and contents sheets. */
@Composable
internal fun BoxScope.NovelTextToolsLayer(
    state: NovelReaderUiState,
    onEvent: (NovelReaderEvent) -> Unit,
) {
    val tools = state.tools
    val spacing = LocalTachiSpacing.current
    var isNoteOpen by rememberSaveable { mutableStateOf(false) }
    val copy = rememberCopy()

    SearchLayer(state = state, onEvent = onEvent)

    val selection = tools.selection
    val chapterText =
        selection?.let { selected ->
            state.chapters.firstOrNull { it.path == selected.chapterPath }?.text
        }

    val selectedText =
        if (selection != null && chapterText != null) {
            chapterText.substring(startIndex = selection.start, endIndex = selection.end)
        } else {
            null
        }

    if (selectedText != null) {
        Box(
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(spacing.large),
        ) {
            NovelSelectionBar(
                onCopy = {
                    copy(selectedText)
                    onEvent(NovelReaderToolEvent.SelectionCleared)
                },
                onHighlight = { color -> onEvent(NovelReaderToolEvent.HighlightRequested(color)) },
                onNote = { isNoteOpen = true },
                onDismiss = { onEvent(NovelReaderToolEvent.SelectionCleared) },
            )
        }
    }

    if (isNoteOpen && selectedText != null) {
        NovelHighlightEditor(
            draft = NovelHighlightDraft(passage = selectedText),
            onSave = { color, note ->
                isNoteOpen = false
                onEvent(NovelReaderToolEvent.HighlightRequested(color = color, note = note))
            },
            onDelete = null,
            onDismiss = { isNoteOpen = false },
        )
    }

    HighlightEditor(state = state, onEvent = onEvent)
    ToolSheet(state = state, onEvent = onEvent)
    PopupSlot(state = state, onEvent = onEvent)
}

@Composable
private fun BoxScope.SearchLayer(
    state: NovelReaderUiState,
    onEvent: (NovelReaderEvent) -> Unit,
) {
    val search = state.tools.search

    if (search.isOpen) {
        NovelSearchBar(
            search = search,
            text =
                state.chapters
                    .firstOrNull { it.path == search.chapterPath }
                    ?.text
                    .orEmpty(),
            onEvent = onEvent,
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
        )
    }
}

// The footnote, link or illustration a tap opened, and what came of saving or sharing the illustration.
@Composable
private fun PopupSlot(
    state: NovelReaderUiState,
    onEvent: (NovelReaderEvent) -> Unit,
) {
    state.tools.popup?.let { popup ->
        NovelPopupLayer(
            popup = popup,
            onDismiss = { onEvent(NovelReaderToolEvent.PopupDismissed) },
            onExport = { source, isShare ->
                onEvent(NovelReaderToolEvent.ImageExportRequested(source = source, isShare = isShare))
            },
        )
    }

    NovelImageOutcomeEffect(
        outcome = state.tools.imageOutcome,
        onShow = { onEvent(NovelReaderToolEvent.ImageOutcomeShown) },
    )
}

@Composable
private fun HighlightEditor(
    state: NovelReaderUiState,
    onEvent: (NovelReaderEvent) -> Unit,
) {
    val highlight = state.tools.editing ?: return
    val id = highlight.id ?: return

    NovelHighlightEditor(
        draft =
            NovelHighlightDraft(
                passage = highlight.text,
                color = NovelHighlightColor.fromIndex(highlight.color),
                note = highlight.note,
            ),
        onSave = { color, note ->
            onEvent(NovelReaderToolEvent.HighlightEdited(id = id, color = color, note = note))
        },
        onDelete = { onEvent(NovelReaderToolEvent.HighlightDeleted(id)) },
        onDismiss = { onEvent(NovelReaderToolEvent.HighlightEditorDismissed) },
    )
}

@Composable
private fun ToolSheet(
    state: NovelReaderUiState,
    onEvent: (NovelReaderEvent) -> Unit,
) {
    val export = rememberMarkdownExport(markdown = { state.highlightsMarkdown() })
    val tools = state.tools

    if (tools.sheet == NovelToolSheet.HIGHLIGHTS) {
        NovelHighlightsSheet(tools = tools, onEvent = onEvent, onExport = { export(state.highlightsFileName()) })
    }

    if (tools.sheet == NovelToolSheet.CONTENTS) {
        ReaderChaptersSheet(
            chapters = remember(tools.contents) { tools.contents.map { entry -> entry.toReaderItem() } },
            currentPath = state.currentChapterPath,
            onPick = { path -> onEvent(NovelReaderToolEvent.ContentsEntrySelected(path)) },
            onBookmark = { path, color -> onEvent(NovelReaderEvent.BookmarkToggled(path = path, color = color)) },
            onDismiss = { onEvent(NovelReaderToolEvent.SheetChanged(NovelToolSheet.NONE)) },
        )
    }
}

@Composable
internal fun rememberCopy(): (String) -> Unit {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()

    return remember(clipboard, scope) {
        { text -> scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(text, text))) } }
    }
}

@Composable
private fun rememberMarkdownExport(markdown: () -> String): (String) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Written from what is stored when the picker answers: the activity may have been recreated under it.
    val current by rememberUpdatedState(markdown)
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(MARKDOWN_MIME)) { uri ->
            if (uri != null) scope.launch { writeExport(context = context, uri = uri, text = current()) }
        }

    return { name -> context.launchPicker { launcher.launch(name) } }
}

// A one-off write to the file the user picked; the reader's injected dispatcher is not reachable from here.
@Suppress("InjectDispatcher")
private suspend fun writeExport(
    context: Context,
    uri: Uri,
    text: String,
) {
    val isWritten =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream -> stream.write(text.toByteArray()) } !=
                    null
            }.getOrDefault(false)
        }

    val message = if (isWritten) R.string.novel_reader_exported else R.string.novel_reader_export_failed

    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
}
