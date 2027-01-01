package eu.kanade.tachiyomi.feature.reader.novel.screens

import android.content.ClipData
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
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
import androidx.compose.ui.layout.onSizeChanged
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
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelTextSelection
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelToolSheet
import eu.kanade.tachiyomi.feature.reader.novel.state.highlightsFileName
import eu.kanade.tachiyomi.feature.reader.novel.state.highlightsMarkdown
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderBarEdge
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderChaptersSheet
import eu.kanade.tachiyomi.feature.reader.shared.components.readerBarEnter
import eu.kanade.tachiyomi.feature.reader.shared.components.readerBarExit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MARKDOWN_MIME = "text/markdown"

/** The search bar, the selection tools, the highlight editor and the highlight and contents sheets. */
@Composable
internal fun BoxScope.NovelTextToolsLayer(
    state: NovelReaderUiState,
    onEvent: (NovelReaderEvent) -> Unit,
    onSearchBarResize: (height: Int) -> Unit,
) {
    SearchLayer(state = state, onEvent = onEvent, onResize = onSearchBarResize)
    SelectionLayer(state = state, onEvent = onEvent)
    HighlightEditor(state = state, onEvent = onEvent)
    ToolSheet(state = state, onEvent = onEvent)
    PopupSlot(state = state, onEvent = onEvent)
}

@Composable
private fun BoxScope.SelectionLayer(
    state: NovelReaderUiState,
    onEvent: (NovelReaderEvent) -> Unit,
) {
    val selection = state.tools.selection
    val selectedText = selection?.let { selected -> state.selectedText(selected) }
    // Kept with the passage it is for, so a note left open in a closed app never opens over another selection.
    var notedStart by rememberSaveable { mutableStateOf<Int?>(null) }
    val copy = rememberCopy()
    val clear = { onEvent(NovelReaderToolEvent.SelectionCleared) }

    BackHandler(enabled = selectedText != null, onBack = clear)

    AnimatedVisibility(
        visible = selectedText != null,
        modifier = Modifier.align(Alignment.BottomCenter),
        enter = readerBarEnter(ReaderBarEdge.BOTTOM),
        exit = readerBarExit(ReaderBarEdge.BOTTOM),
    ) {
        NovelSelectionBar(
            onCopy = {
                selectedText?.let(copy)
                clear()
            },
            onHighlight = { color -> onEvent(NovelReaderToolEvent.HighlightRequested(color)) },
            onNote = { notedStart = selection?.start },
            onDismiss = clear,
            modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(LocalTachiSpacing.current.large),
        )
    }

    if (selectedText != null && notedStart == selection.start) {
        NovelHighlightEditor(
            draft = NovelHighlightDraft(passage = selectedText),
            onSave = { color, note ->
                notedStart = null
                onEvent(NovelReaderToolEvent.HighlightRequested(color = color, note = note))
            },
            onDelete = null,
            onDismiss = { notedStart = null },
        )
    }
}

private fun NovelReaderUiState.selectedText(selection: NovelTextSelection): String? {
    val chapter = chapters.firstOrNull { chapter -> chapter.path == selection.chapterPath } ?: return null

    return chapter.text.substring(startIndex = selection.start, endIndex = selection.end)
}

@Composable
private fun BoxScope.SearchLayer(
    state: NovelReaderUiState,
    onEvent: (NovelReaderEvent) -> Unit,
    onResize: (height: Int) -> Unit,
) {
    val enter = readerBarEnter(ReaderBarEdge.TOP)
    val exit = readerBarExit(ReaderBarEdge.TOP)

    BackHandler(enabled = state.tools.search.isOpen) {
        onEvent(NovelReaderToolEvent.SearchVisibilityChanged(isOpen = false))
    }

    // The bar that leaves keeps the search it had, which closing clears.
    AnimatedContent(
        targetState = state.tools.search,
        modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
        transitionSpec = {
            ContentTransform(targetContentEnter = enter, initialContentExit = exit, sizeTransform = null)
        },
        label = "search",
        contentKey = { search -> search.isOpen },
    ) { search ->
        if (search.isOpen) {
            NovelSearchBar(
                search = search,
                text =
                    state.chapters
                        .firstOrNull { it.path == search.chapterPath }
                        ?.text
                        .orEmpty(),
                onEvent = onEvent,
                modifier = Modifier.fillMaxWidth().onSizeChanged { size -> onResize(size.height) },
            )
        }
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
