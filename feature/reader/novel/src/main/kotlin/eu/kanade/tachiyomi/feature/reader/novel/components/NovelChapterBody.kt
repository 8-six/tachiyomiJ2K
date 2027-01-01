package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.tachiyomi.core.novel.document.NovelChapterDocument
import eu.kanade.tachiyomi.core.novel.document.linkAt
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelChapterText
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelParagraphBreaks
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderToolEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderUiState
import eu.kanade.tachiyomi.feature.reader.novel.state.imageAt
import eu.kanade.tachiyomi.feature.reader.novel.state.marksOf
import kotlin.math.ceil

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
    val document = chapter.document?.takeIf { parsed -> parsed.text == chapter.text }
    val text = rememberDecoratedText(chapter = chapter, state = state)
    val shownText = remember(text, document) { text.withPlainTables(document) }
    val marks = rememberMarks(chapter = chapter, state = state, document = document)

    val margin = state.settings.horizontalMargin.dp
    val rubies = remember(chapter.document, chapter.text) { rubySpans(chapter) }
    val measurer = rememberTextMeasurer()

    val currentState by rememberUpdatedState(state)
    val currentChapter by rememberUpdatedState(chapter)
    val currentOnEvent by rememberUpdatedState(onEvent)
    val tableGestures = rememberTableGestures(chapter = chapter, state = state, onEvent = onEvent)

    val offsetAt = { position: Offset -> layouts[chapter.path]?.getOffsetForPosition(position) }
    val selecting =
        Modifier.selectingWords(
            chapterPath = chapter.path,
            offsetAt = offsetAt,
            isInTable = { offset -> document.hasTableAt(offset) },
            onEvent = { event -> currentOnEvent(event) },
        )
    val ruby =
        Modifier
            .rubyAnnotations(rubies = rubies, measurer = measurer, style = style, layout = { layouts[chapter.path] })

    val tapping =
        Modifier.tappingText(chapterPath = chapter.path) { position ->
            currentOnEvent(tapEvent(state = currentState, chapter = currentChapter, offset = offsetAt(position)))
        }

    // Illustrations and tables are placeholders as wide as a line, so they need the width the text gets laid out in.
    BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(horizontal = margin)) {
        val lineWidth = placeholderWidth(maxWidth = constraints.maxWidth, style = style, density = LocalDensity.current)
        val images = rememberInlineImages(chapter = chapter, lineWidth = lineWidth)
        val rules = rememberInlineRules(document = document, lineWidth = lineWidth, color = style.color)
        val tables =
            rememberInlineTables(
                document = document,
                text = text,
                style = style,
                lineWidth = lineWidth,
                gestures = tableGestures,
            )

        Text(
            text = shownText,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .textMarks(layout = { layouts[chapter.path] }, marks = marks)
                    .then(ruby)
                    .then(selecting)
                    .then(tapping),
            style = style,
            inlineContent = images + rules + tables,
            onTextLayout = { result -> layouts[chapter.path] = result },
        )
    }
}

// The chapter text with its document styles, paragraph spacing and bionic reading. Highlights, search matches and
// the selection are painted behind it as marks, so changing them does not lay the chapter out again.
@Composable
internal fun rememberDecoratedText(
    chapter: NovelChapterText,
    state: NovelReaderUiState,
): AnnotatedString {
    val accent = MaterialTheme.colorScheme.primary
    val document = chapter.document?.takeIf { parsed -> parsed.text == chapter.text }
    val isBionic = state.settings.isBionic
    val spacing = state.settings.paragraphSpacingTenths
    val lineHeight = state.settings.lineHeightTenths
    val breaks =
        remember(chapter.text, document) { NovelParagraphBreaks.find(text = chapter.text, document = document) }

    return remember(chapter.text, document, accent, isBionic, breaks, spacing, lineHeight) {
        decoratedText(text = chapter.text, document = document, accent = accent)
            .withBionic(isBionic)
            .withParagraphSpacing(breaks = breaks, spacingTenths = spacing, lineHeightTenths = lineHeight)
    }
}

@Composable
private fun rememberMarks(
    chapter: NovelChapterText,
    state: NovelReaderUiState,
    document: NovelChapterDocument?,
): NovelMarks {
    val accent = MaterialTheme.colorScheme.primary
    val tools = state.tools

    return remember(tools, chapter.path, document, chapter.text, accent) {
        NovelMarks(
            marks = tools.marksOf(chapterPath = chapter.path, document = document, length = chapter.text.length),
            colors = NovelMarkColors(accent = accent),
        )
    }
}

// A tap on a table cell acts like a tap on the text, and a long press there starts a selection at the cell's word.
@Composable
internal fun rememberTableGestures(
    chapter: NovelChapterText,
    state: NovelReaderUiState,
    onEvent: (NovelReaderEvent) -> Unit,
): NovelTableGestures {
    val currentState by rememberUpdatedState(state)
    val currentChapter by rememberUpdatedState(chapter)
    val currentOnEvent by rememberUpdatedState(onEvent)

    return remember(chapter.path) {
        NovelTableGestures(
            onTap = { offset -> currentOnEvent(tapEvent(currentState, currentChapter, offset)) },
            onLongPress = { offset ->
                currentOnEvent(NovelReaderToolEvent.SelectionStarted(currentChapter.path, offset))
            },
            onDrag = { offset -> currentOnEvent(NovelReaderToolEvent.SelectionExtended(offset)) },
        )
    }
}

/**
 * The width in pixels of a placeholder that fills a line of [maxWidth]: less the first-line indent, which every
 * illustration and table paragraph starts with, and less one pixel, because the width goes through sp and back and
 * a placeholder a fraction wider than the line would stick out past the margin.
 */
internal fun placeholderWidth(
    maxWidth: Int,
    style: TextStyle,
    density: Density,
): Int {
    val indent = style.textIndent?.firstLine ?: TextUnit.Unspecified
    val indentPx =
        when {
            indent.isEm && style.fontSize.isSp -> with(density) { (style.fontSize.value * indent.value).sp.toPx() }
            indent.isSp -> with(density) { indent.toPx() }
            else -> 0f
        }

    return (maxWidth - ceil(indentPx).toInt() - 1).coerceAtLeast(1)
}

private fun Modifier.tappingText(
    chapterPath: String,
    onTap: (Offset) -> Unit,
): Modifier = pointerInput(chapterPath) { detectTapGestures(onTap = onTap) }

// A long press selects the word at its offset, and dragging after it extends the selection. A long press on a table
// is left to the table's own handler, which knows the cell under it.
private fun Modifier.selectingWords(
    chapterPath: String,
    offsetAt: (Offset) -> Int?,
    isInTable: (Int) -> Boolean,
    onEvent: (NovelReaderEvent) -> Unit,
): Modifier =
    pointerInput(chapterPath) {
        detectDragGesturesAfterLongPress(
            onDragStart = { position ->
                offsetAt(position)?.takeUnless(isInTable)?.let { offset ->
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
