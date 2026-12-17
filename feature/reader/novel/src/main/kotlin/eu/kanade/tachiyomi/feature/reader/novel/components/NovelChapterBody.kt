package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelChapterText
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderToolEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderUiState

/**
 * One chapter's text with its highlights, search matches and selection, laid out into [layouts]. A long press selects
 * a word and dragging extends it; a tap on a highlight edits it, a tap elsewhere closes the selection or the menu.
 */
@Composable
internal fun NovelChapterBody(
    chapter: NovelChapterText,
    state: NovelReaderUiState,
    style: TextStyle,
    layouts: SnapshotStateMap<String, TextLayoutResult>,
    onEvent: (NovelReaderEvent) -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val tools = state.tools
    val text =
        remember(chapter.text, tools, accent) {
            decoratedText(chapterPath = chapter.path, text = chapter.text, tools = tools, accent = accent)
        }

    val currentState by rememberUpdatedState(state)
    val currentOnEvent by rememberUpdatedState(onEvent)
    val offsetAt = { position: Offset -> layouts[chapter.path]?.getOffsetForPosition(position) }
    val selecting =
        Modifier.pointerInput(chapter.path) {
            detectDragGesturesAfterLongPress(
                onDragStart = { position ->
                    offsetAt(position)?.let { offset ->
                        currentOnEvent(NovelReaderToolEvent.SelectionStarted(chapter.path, offset))
                    }
                },
                onDrag = { change, _ ->
                    offsetAt(change.position)?.let { offset ->
                        currentOnEvent(NovelReaderToolEvent.SelectionExtended(offset))
                    }
                },
            )
        }

    val tapping =
        Modifier.pointerInput(chapter.path) {
            detectTapGestures { position ->
                currentOnEvent(tapEvent(state = currentState, chapterPath = chapter.path, offset = offsetAt(position)))
            }
        }

    Text(
        text = text,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = state.settings.horizontalMargin.dp)
                .then(selecting)
                .then(tapping),
        style = style,
        onTextLayout = { result -> layouts[chapter.path] = result },
    )
}

private fun tapEvent(
    state: NovelReaderUiState,
    chapterPath: String,
    offset: Int?,
): NovelReaderEvent {
    val highlightId = offset?.let { at -> state.tools.highlightAt(chapterPath = chapterPath, offset = at)?.id }

    return when {
        highlightId != null -> NovelReaderToolEvent.HighlightTapped(highlightId)
        state.tools.selection != null -> NovelReaderToolEvent.SelectionCleared
        else -> NovelReaderEvent.MenuToggled
    }
}
