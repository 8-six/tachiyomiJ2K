package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.core.ui.markup.MarkupText
import eu.kanade.tachiyomi.core.ui.markup.linkedMarkup
import eu.kanade.tachiyomi.core.ui.markup.styledMarkup
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryHeader
import kotlin.math.ceil

const val ENTRY_DESCRIPTION_TAG = "entry_description"
const val ENTRY_DESCRIPTION_TOGGLE_TAG = "entry_description_toggle"

/** The tag of a genre chip. */
fun entryGenreTag(genre: String): String = "entry_genre_$genre"

private const val COLLAPSED_LINES = 3
private const val FADE_START = 0.3f
private const val FADE_END_ALPHA = 0.85f

// Far more than the folded lines hold on any screen width, so a cut text still reads as cut.
private const val COLLAPSED_CHARS = 600

private val PictureMaxHeight = 360.dp

// The folded text leaves room for its chevron, so the arrow never covers a line.
private val FoldedSpace = 20.dp
private val ChevronDrop = 12.dp
private val PlaceholderWidths = listOf(1f, 1f, 0.6f)
private const val PLACEHOLDER_GAP_SHARE = 5

/**
 * J2K's description: three folded lines over one scrolling row of genres; unfolded, the whole text with its links and
 * pictures over every genre. A tap on the text or the More and Less button folds and unfolds it, while [isFoldable].
 */
@Suppress("LongParameterList", "CognitiveComplexMethod") // Separate inputs; the folded and unfolded parts.
@Composable
internal fun EntryDescriptionBlock(
    header: EntryHeader,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    onGenreSearch: (genre: String, isGlobal: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    isFoldable: Boolean = true,
    /** The description may still arrive, so its absence is not said yet. */
    isPending: Boolean = false,
) {
    val description = header.description
    // Whether the folded text was cut; only a cut text, pictures or genres give the button something to unfold.
    var isCut by remember(description) { mutableStateOf(false) }
    val hasMore = isExpanded || isCut || description.images.isNotEmpty() || header.genres.isNotEmpty()
    val isToggleShown = isFoldable && hasMore

    // Everything under the text moves by this one value; two of their own let the tags and the rows run ahead of it.
    val unfolding = rememberUnfolding(isExpanded)

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = LocalTachiSpacing.current.scaled(16.dp))
                .clipToBounds(),
    ) {
        FadedDescription(
            isCut = isCut && isFoldable,
            unfolding = unfolding,
            onToggle = onToggle,
        ) { textModifier ->
            DescriptionText(
                description = description,
                unfolding = unfolding,
                onToggle = onToggle.takeIf { isToggleShown },
                onCut = { cut -> isCut = cut },
                modifier = textModifier,
                isPending = isPending,
            )
        }

        if (!unfolding.isFolded && description.images.isNotEmpty()) {
            Column(modifier = Modifier.unfoldsWith(unfolding)) {
                description.images.forEach { url -> DescriptionPicture(url = url) }
            }
        }

        GenreTags(header = header, unfolding = unfolding, onGenreSearch = onGenreSearch) {
            // A cut text has its chevron over the fade above; only tags or pictures to unfold put it here.
            if (isToggleShown && !isCut) ToggleButton(isExpanded = false, onClick = onToggle)
        }

        if (!unfolding.isFolded && isFoldable) {
            ToggleButton(
                isExpanded = true,
                onClick = onToggle,
                modifier = Modifier.align(Alignment.CenterHorizontally).unfoldsWith(unfolding),
            )
        }
    }
}

// The folded description's three lines, held while the work's details are on their way.
@Composable
private fun DescriptionPlaceholder(modifier: Modifier = Modifier) {
    val line =
        with(LocalDensity.current) {
            MaterialTheme.typography.bodyMedium.lineHeight
                .toDp()
        }

    // The chapters' placeholder under it says that the page is loading.
    Column(modifier = modifier.fillMaxWidth()) {
        PlaceholderWidths.forEach { width ->
            Box(
                modifier =
                    Modifier
                        .padding(vertical = line / PLACEHOLDER_GAP_SHARE)
                        .fillMaxWidth(width)
                        .height(line - line / PLACEHOLDER_GAP_SHARE * 2)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.shapes.extraSmall),
            )
        }
    }
}

// Folded, the text fades out under the chevron, as J2K's does; both leave as the text unfolds.
@Suppress("ktlint:tachi:fixed-gap") // The folded text is measured with this room.
@Composable
private fun FadedDescription(
    isCut: Boolean,
    unfolding: Unfolding,
    onToggle: () -> Unit,
    text: @Composable (Modifier) -> Unit,
) {
    val background = MaterialTheme.colorScheme.background

    Box(modifier = Modifier.fillMaxWidth()) {
        text(Modifier.padding(bottom = if (isCut && unfolding.isFolded) FoldedSpace else 0.dp))

        if (isCut && !unfolding.isUnfolded) {
            val fade =
                Brush.verticalGradient(
                    FADE_START to background.copy(alpha = 0f),
                    1f to background.copy(alpha = FADE_END_ALPHA),
                )

            Box(modifier = Modifier.matchParentSize().fadesWith(unfolding).background(fade))
            ToggleButton(
                isExpanded = false,
                onClick = onToggle,
                modifier = Modifier.align(Alignment.BottomCenter).offset(y = ChevronDrop).fadesWith(unfolding),
            )
        }
    }
}

// The whole text, cut at the folded lines and uncovered as the block unfolds.
private class FoldedLines {
    var bottom = 0
    var isCut = false
}

private fun Modifier.uncoversWith(
    unfolding: Unfolding,
    lines: FoldedLines,
): Modifier =
    clipToBounds().layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        // Measuring the text tells where its folded lines end.
        val folded = if (lines.isCut) lines.bottom + FoldedSpace.roundToPx() else placeable.height

        layout(width = placeable.width, height = unfolding.between(folded = folded, unfolded = placeable.height)) {
            placeable.place(x = 0, y = 0)
        }
    }

@Suppress("CognitiveComplexMethod", "LongParameterList") // The empty, awaited, folded and selectable states.
@Composable
private fun DescriptionText(
    description: MarkupText,
    unfolding: Unfolding,
    onToggle: (() -> Unit)?,
    onCut: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    isPending: Boolean = false,
) {
    if (description.isBlank && isPending) {
        DescriptionPlaceholder(modifier = modifier)
    } else if (description.isBlank) {
        Text(
            modifier = modifier,
            text = stringResource(R.string.entry_no_description),
            style = MaterialTheme.typography.bodyMedium,
            fontStyle = FontStyle.Italic,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        // The folded view needs a few lines only; laying out the whole text for them costs ~2 ms a pass.
        // Its line breaks and styles are the unfolded ones, so unfolding only adds lines.
        val folded =
            remember(description) {
                styledMarkup(description).let { text ->
                    text.subSequence(startIndex = 0, endIndex = text.length.coerceAtMost(COLLAPSED_CHARS))
                }
            }

        // Until the fold ends the text stays whole, so its lines leave with the edge that covers them.
        val isWhole = !unfolding.isFolded
        val lines = remember(description) { FoldedLines() }

        // As in J2K, the expanded description can be selected and copied with a long press.
        val text: @Composable (Modifier) -> Unit = { textModifier ->
            Text(
                text = if (isWhole) linkedMarkup(description) else folded,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (isWhole) Int.MAX_VALUE else COLLAPSED_LINES,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { layout ->
                    lines.isCut = layout.hasVisualOverflow || layout.lineCount > COLLAPSED_LINES
                    lines.bottom =
                        ceil(layout.getLineBottom(minOf(a = layout.lineCount, b = COLLAPSED_LINES) - 1)).toInt()
                    onCut(lines.isCut)
                },
                modifier =
                    textModifier
                        .fillMaxWidth()
                        .clickable(enabled = onToggle != null, onClick = { onToggle?.invoke() })
                        .testTag(ENTRY_DESCRIPTION_TAG),
            )
        }

        if (isWhole) {
            SelectionContainer(modifier = modifier.uncoversWith(unfolding = unfolding, lines = lines)) {
                text(Modifier)
            }
        } else {
            text(modifier)
        }
    }
}

@Composable
private fun DescriptionPicture(url: String) {
    AsyncImage(
        model = url,
        contentDescription = stringResource(R.string.entry_description_picture),
        contentScale = ContentScale.Fit,
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(max = PictureMaxHeight)
                .padding(top = LocalTachiSpacing.current.scaled(8.dp)),
    )
}

// J2K's chevron alone; its label stays for screen readers.
@Composable
private fun ToggleButton(
    isExpanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(if (isExpanded) R.string.entry_description_less else R.string.entry_description_more)

    TachiTooltip(label = label, modifier = modifier) {
        TachiIconButton(onClick = onClick, modifier = Modifier.testTag(ENTRY_DESCRIPTION_TOGGLE_TAG)) {
            Icon(
                imageVector = if (isExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
