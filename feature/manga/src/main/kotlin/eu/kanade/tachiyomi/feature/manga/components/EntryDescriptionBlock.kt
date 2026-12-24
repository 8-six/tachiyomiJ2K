package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryDescription
import eu.kanade.tachiyomi.feature.manga.state.EntryHeader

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
@Suppress("LongParameterList") // The fold state and the two callbacks are separate inputs.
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

    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp).animateContentSize()) {
        FadedDescription(isFaded = !isExpanded && isCut, onToggle = onToggle) { textModifier ->
            DescriptionText(
                description = description,
                isExpanded = isExpanded,
                onToggle = onToggle.takeIf { isToggleShown },
                onCut = { cut -> isCut = cut },
                modifier = textModifier,
                isPending = isPending,
            )
        }

        if (isExpanded) {
            description.images.forEach { url -> DescriptionPicture(url = url) }
            GenreFlow(header = header, onGenreSearch = onGenreSearch)
        } else {
            Row(
                modifier = Modifier.padding(top = EntryTagsGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GenreRow(header = header, onGenreSearch = onGenreSearch, modifier = Modifier.weight(1f))

                // A cut text has its chevron over the fade above; only tags or pictures to unfold put it here.
                if (isToggleShown && !isCut) ToggleButton(isExpanded = false, onClick = onToggle)
            }
        }

        if (isExpanded && isFoldable) {
            ToggleButton(
                isExpanded = true,
                onClick = onToggle,
                modifier = Modifier.align(Alignment.CenterHorizontally),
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

// Folded, the text fades out under the chevron, as J2K's does.
@Composable
private fun FadedDescription(
    isFaded: Boolean,
    onToggle: () -> Unit,
    text: @Composable (Modifier) -> Unit,
) {
    val background = MaterialTheme.colorScheme.background

    Box(modifier = Modifier.fillMaxWidth()) {
        text(Modifier.padding(bottom = if (isFaded) FoldedSpace else 0.dp))

        if (isFaded) {
            val fade =
                Brush.verticalGradient(
                    FADE_START to background.copy(alpha = 0f),
                    1f to background.copy(alpha = FADE_END_ALPHA),
                )

            Box(modifier = Modifier.matchParentSize().background(fade))
            ToggleButton(
                isExpanded = false,
                onClick = onToggle,
                modifier = Modifier.align(Alignment.BottomCenter).offset(y = ChevronDrop),
            )
        }
    }
}

@Suppress("CognitiveComplexMethod", "LongParameterList") // The empty, awaited, folded and selectable states.
@Composable
private fun DescriptionText(
    description: EntryDescription,
    isExpanded: Boolean,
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
        val folded = remember(description) { AnnotatedString(description.collapsed.take(COLLAPSED_CHARS)) }

        // As in J2K, the expanded description can be selected and copied with a long press.
        val text: @Composable (Modifier) -> Unit = { textModifier ->
            Text(
                text = if (isExpanded) linked(description) else folded,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (isExpanded) Int.MAX_VALUE else COLLAPSED_LINES,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { layout -> if (!isExpanded) onCut(layout.hasVisualOverflow) },
                modifier =
                    textModifier
                        .fillMaxWidth()
                        .clickable(enabled = onToggle != null, onClick = { onToggle?.invoke() })
                        .testTag(ENTRY_DESCRIPTION_TAG),
            )
        }

        if (isExpanded) SelectionContainer(modifier = modifier) { text(Modifier) } else text(modifier)
    }
}

@Composable
private fun linked(description: EntryDescription): AnnotatedString {
    val linkStyle =
        TextLinkStyles(
            style = SpanStyle(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline),
        )

    return remember(description, linkStyle) {
        buildAnnotatedString {
            append(description.text)
            description.links.forEach { link ->
                addLink(LinkAnnotation.Url(url = link.url, styles = linkStyle), start = link.start, end = link.end)
            }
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
                .padding(top = 8.dp),
    )
}

@Composable
private fun GenreRow(
    header: EntryHeader,
    onGenreSearch: (genre: String, isGlobal: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val genres = header.genres

    // A lazy row composes and measures only the tags on screen; a work with many genres made the
    // scrolling Row lay out every tag in the entry's first frame.
    LazyRow(
        // Each tag's 48dp touch target already spaces it from the text.
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(genres, key = { genre -> genre }, contentType = { "genre" }) { genre ->
            GenreTag(genre = genre, onGenreSearch = onGenreSearch)
        }
    }
}

@Composable
private fun GenreFlow(
    header: EntryHeader,
    onGenreSearch: (genre: String, isGlobal: Boolean) -> Unit,
) {
    val genres = header.genres

    if (genres.isEmpty()) return

    FlowRow(
        // Each tag's 48dp touch target already spaces the lines apart.
        modifier = Modifier.fillMaxWidth().padding(top = EntryTagsGap),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        genres.forEach { genre -> GenreTag(genre = genre, onGenreSearch = onGenreSearch) }
    }
}

// J2K's genre chips search the work's source on a tap and every source on a long press.
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GenreTag(
    genre: String,
    onGenreSearch: (genre: String, isGlobal: Boolean) -> Unit,
) {
    val globalLabel = stringResource(R.string.entry_genre_search_all)

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = MaterialTheme.shapes.small,
        modifier =
            Modifier
                .minimumInteractiveComponentSize()
                .clip(MaterialTheme.shapes.small)
                .testTag(entryGenreTag(genre))
                .combinedClickable(
                    onClickLabel = stringResource(R.string.entry_genre_search),
                    role = Role.Button,
                    onLongClickLabel = globalLabel,
                    onLongClick = { onGenreSearch(genre, true) },
                    onClick = { onGenreSearch(genre, false) },
                ),
    ) {
        Text(
            text = genre,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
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
        IconButton(onClick = onClick, modifier = Modifier.testTag(ENTRY_DESCRIPTION_TOGGLE_TAG)) {
            Icon(
                imageVector = if (isExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
