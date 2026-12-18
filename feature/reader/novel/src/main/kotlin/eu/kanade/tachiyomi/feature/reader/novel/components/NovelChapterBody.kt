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
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.novel.document.linkAt
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelChapterText
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelParagraphBreaks
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderToolEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderUiState
import eu.kanade.tachiyomi.feature.reader.novel.state.imageAt
import eu.kanade.tachiyomi.feature.reader.novel.state.marksOf

/**
 * One chapter's text with its rich styles, illustrations, ruby, highlights, search matches and selection, laid out
 * into [layouts]. A long press selects a word and dragging extends it; a tap on a highlight edits it, a tap on a link
 * or an illustration follows or opens it, a tap elsewhere closes the selection or the menu.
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
    val document = chapter.document?.takeIf { parsed -> parsed.text == chapter.text }
    val isBionic = state.settings.isBionic
    val spacing = state.settings.paragraphSpacingTenths
    val lineHeight = state.settings.lineHeightTenths
    val breaks =
        remember(chapter.text, document) { NovelParagraphBreaks.find(text = chapter.text, document = document) }

    val text =
        remember(chapter.text, document, accent, isBionic, breaks, spacing, lineHeight) {
            decoratedText(text = chapter.text, document = document, accent = accent)
                .withBionic(isBionic)
                .withParagraphSpacing(breaks = breaks, spacingTenths = spacing, lineHeightTenths = lineHeight)
        }

    val marks =
        remember(tools, chapter.path, document, chapter.text, accent) {
            NovelMarks(
                marks = tools.marksOf(chapterPath = chapter.path, document = document, length = chapter.text.length),
                colors = NovelMarkColors(accent = accent),
            )
        }

    val margin = state.settings.horizontalMargin.dp
    val images = rememberInlineImages(chapter = chapter, style = style, horizontalMargin = margin)
    val rubies = remember(chapter.document, chapter.text) { rubySpans(chapter) }
    val measurer = rememberTextMeasurer()

    val currentState by rememberUpdatedState(state)
    val currentChapter by rememberUpdatedState(chapter)
    val currentOnEvent by rememberUpdatedState(onEvent)
    val offsetAt = { position: Offset -> layouts[chapter.path]?.getOffsetForPosition(position) }
    val selecting =
        Modifier.selectingWords(
            chapterPath = chapter.path,
            offsetAt = offsetAt,
            onEvent = { event -> currentOnEvent(event) },
        )
    val ruby =
        Modifier
            .rubyAnnotations(rubies = rubies, measurer = measurer, style = style, layout = { layouts[chapter.path] })

    val tapping =
        Modifier.pointerInput(chapter.path) {
            detectTapGestures { position ->
                currentOnEvent(tapEvent(state = currentState, chapter = currentChapter, offset = offsetAt(position)))
            }
        }

    Text(
        text = text,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = margin)
                .textMarks(layout = { layouts[chapter.path] }, marks = marks)
                .then(ruby)
                .then(selecting)
                .then(tapping),
        style = style,
        inlineContent = images,
        onTextLayout = { result -> layouts[chapter.path] = result },
    )
}

// A long press selects the word at its offset, and dragging after it extends the selection.
private fun Modifier.selectingWords(
    chapterPath: String,
    offsetAt: (Offset) -> Int?,
    onEvent: (NovelReaderEvent) -> Unit,
): Modifier =
    pointerInput(chapterPath) {
        detectDragGesturesAfterLongPress(
            onDragStart = { position ->
                offsetAt(position)?.let { offset ->
                    onEvent(NovelReaderToolEvent.SelectionStarted(chapterPath, offset))
                }
            },
            onDrag = { change, _ ->
                offsetAt(change.position)?.let { offset -> onEvent(NovelReaderToolEvent.SelectionExtended(offset)) }
            },
        )
    }

/**
 * What a tap at [offset] of [chapter] does: highlights and the selection first, then links and illustrations, then the
 * chrome.
 */
internal fun tapEvent(
    state: NovelReaderUiState,
    chapter: NovelChapterText,
    offset: Int?,
): NovelReaderEvent {
    val toolTap = textToolTap(state = state, chapter = chapter, offset = offset)
    val document = chapter.document?.takeIf { parsed -> parsed.text == chapter.text }
    val link = offset?.let { at -> document?.linkAt(at) }
    val image = offset?.let { at -> document?.imageAt(at) }
    val imageSource = image?.let { block -> chapter.imageSources[block.resource] }

    return when {
        toolTap != null -> toolTap
        link != null -> NovelReaderToolEvent.LinkTapped(chapterPath = chapter.path, target = link)
        imageSource != null -> NovelReaderToolEvent.ImageTapped(source = imageSource, description = image.alt)
        else -> NovelReaderEvent.MenuToggled
    }
}
