package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiCoverLabel
import eu.kanade.tachiyomi.core.ui.components.TachiWorkRow
import eu.kanade.tachiyomi.core.ui.components.coverBadgeOverhang
import eu.kanade.tachiyomi.core.ui.cover.CoverCaption
import eu.kanade.tachiyomi.core.ui.cover.CoverImage
import eu.kanade.tachiyomi.core.ui.cover.CoverSelectedMark
import eu.kanade.tachiyomi.core.ui.cover.CoverTitle
import eu.kanade.tachiyomi.core.ui.cover.coverSelectionFrame
import eu.kanade.tachiyomi.core.ui.cover.sourceCover
import eu.kanade.tachiyomi.core.ui.cover.underCover
import eu.kanade.tachiyomi.domain.catalog.CatalogEntry
import eu.kanade.tachiyomi.domain.catalog.CatalogItem
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.state.SourceDisplay
import eu.kanade.tachiyomi.feature.browse.state.SourceLayout

// J2K's uniform cover is 15 wide by 22 tall, and it dims the cover of a work already in the library.
internal const val COVER_ASPECT = 15f / 22f
private const val IN_LIBRARY_ALPHA = 0.34f
private const val TITLE_LINES = 2
private const val BEHIND_TITLE_LINES = 3

/** Half the room between two covers, as in the library: the tile keeps it around itself, inside the press. */
internal val TilePadding = 6.dp
private val OverlayPadding = 4.dp
private val OutlineWidth = 1.dp

/** A result in one of the library's grids: the cover, the title, and the In library badge. */
@Suppress("LongParameterList") // Two screens share this item.
@Composable
internal fun SourceGridItem(
    entry: CatalogEntry,
    display: SourceDisplay,
    onClick: (CatalogItem) -> Unit,
    onLongClick: (CatalogItem) -> Unit,
    modifier: Modifier = Modifier,
    isDuplicate: Boolean = false,
    titleLines: Int = TITLE_LINES,
    pick: EntryPick = EntryPick.UNAVAILABLE,
) {
    val isSelected = pick == EntryPick.ON

    val clicks =
        Modifier.entryClicks(
            entry = entry,
            isDuplicate = isDuplicate,
            pick = pick,
            onClick = onClick,
            onLongClick = onLongClick,
        )

    // No clip on the column: it would round off the badge, which reaches past the cover's corner.
    Column(
        modifier = modifier.coverSelectionFrame(isSelected).then(clicks).padding(scaled(TilePadding)),
    ) {
        SourceCover(
            entry = entry,
            isDuplicate = isDuplicate,
            shape = MaterialTheme.shapes.medium,
            isOutlined = display.isOutlined,
            isSelected = isSelected,
            isTitleBehind = display.layout != SourceLayout.COMPACT,
            modifier = Modifier.fillMaxWidth().aspectRatio(COVER_ASPECT),
        ) {
            if (display.layout == SourceLayout.COMPACT) {
                CoverTitle(
                    title = entry.item.title,
                    author = entry.item.authorText().takeIf { display.isCompactAuthorShown },
                    modifier = Modifier.align(Alignment.BottomStart),
                )
            }

            CoverSelectedMark(isSelected = isSelected)
        }

        if (display.layout == SourceLayout.COMFORTABLE) {
            CoverCaption(
                title = entry.item.title,
                // A shelf keeps one line under each cover.
                author = entry.item.authorText().takeIf { titleLines > 1 },
                titleLines = titleLines,
            )
        }
    }
}

// The author and the artist, named once when they are the same.
private fun CatalogItem.authorText(): String? = listOfNotNull(author, artist).distinct().joinToString().ifBlank { null }

/** A result in J2K's browse list: a small cover, the title and the author. */
@Suppress("LongParameterList") // The duplicate badge comes from the screen's state, beside the entry.
@Composable
internal fun SourceListItem(
    entry: CatalogEntry,
    display: SourceDisplay,
    onClick: (CatalogItem) -> Unit,
    onLongClick: (CatalogItem) -> Unit,
    modifier: Modifier = Modifier,
    isDuplicate: Boolean = false,
    pick: EntryPick = EntryPick.UNAVAILABLE,
) {
    val isSelected = pick == EntryPick.ON

    TachiWorkRow(
        title = entry.item.title,
        cover = {
            SourceCover(
                entry = entry,
                isDuplicate = isDuplicate,
                shape = MaterialTheme.shapes.small,
                isOutlined = display.isOutlined,
                isSelected = isSelected,
                isBadgeShown = false,
                isTitleBehind = false,
            )
        },
        modifier =
            modifier.entryClicks(
                entry = entry,
                isDuplicate = isDuplicate,
                pick = pick,
                onClick = onClick,
                onLongClick = onLongClick,
            ),
        supportingContent =
            entry.item.authorText()?.let { name ->
                { Text(text = name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            },
        trailingContent =
            when {
                entry.isInLibrary -> {
                    { TachiCoverLabel(text = stringResource(R.string.source_in_library)) }
                }

                isDuplicate -> {
                    { TachiCoverLabel(text = stringResource(R.string.source_duplicate), isDuplicate = true) }
                }

                else -> {
                    null
                }
            },
        containerColor = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
    )
}

// The long press picks the result, or adds or removes it, as in J2K; TalkBack offers it as a named action.
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Modifier.entryClicks(
    entry: CatalogEntry,
    isDuplicate: Boolean,
    pick: EntryPick,
    onClick: (CatalogItem) -> Unit,
    onLongClick: (CatalogItem) -> Unit,
): Modifier {
    val description =
        when {
            entry.isInLibrary -> stringResource(R.string.source_entry_in_library, entry.item.title)
            isDuplicate -> stringResource(R.string.source_entry_duplicate, entry.item.title)
            else -> entry.item.title
        }

    val longClickLabel =
        stringResource(
            when {
                pick != EntryPick.UNAVAILABLE -> R.string.source_select
                entry.isInLibrary -> R.string.source_remove_from_library
                else -> R.string.source_add_to_library
            },
        )
    val open = { onClick(entry.item) }
    val hold = { onLongClick(entry.item) }

    return combinedClickable(onClick = open, onLongClick = hold)
        .clearAndSetSemantics {
            contentDescription = description
            role = Role.Button

            if (pick != EntryPick.UNAVAILABLE) selected = pick == EntryPick.ON

            onClick {
                open()
                true
            }

            onLongClick(label = longClickLabel) {
                hold()
                true
            }
        }
}

@Suppress("LongParameterList") // The grid and the list share this cover with different parts shown.
@Composable
private fun SourceCover(
    entry: CatalogEntry,
    isDuplicate: Boolean,
    shape: Shape,
    isOutlined: Boolean,
    isSelected: Boolean,
    isTitleBehind: Boolean,
    modifier: Modifier = Modifier,
    isBadgeShown: Boolean = true,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    val isDimmed = entry.isInLibrary || isDuplicate

    Box(modifier = modifier) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .coverOutline(isShown = isOutlined || isSelected, isSelected = isSelected, shape = shape),
        ) {
            CoverPicture(
                entry = entry,
                shape = shape,
                isTitleBehind = isTitleBehind,
                strength = if (isDimmed) IN_LIBRARY_ALPHA else 1f,
            )

            overlay()
        }

        if (isBadgeShown) {
            CoverStateBadge(entry = entry, isDuplicate = isDuplicate)
        }
    }
}

// The title stays readable behind a cover that is missing or still loading.
@Composable
private fun BoxScope.CoverPicture(
    entry: CatalogEntry,
    shape: Shape,
    isTitleBehind: Boolean,
    strength: Float,
) {
    val url = entry.item.thumbnailUrl
    var isCoverDrawn by remember(url) { mutableStateOf(false) }

    if (isTitleBehind) {
        Text(
            text = entry.item.title,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = BEHIND_TITLE_LINES,
            overflow = TextOverflow.Ellipsis,
            modifier =
                Modifier
                    .alpha(strength)
                    .align(Alignment.Center)
                    .padding(OverlayPadding)
                    .underCover { isCoverDrawn },
        )
    }

    if (url != null) {
        CoverImage(
            model = sourceCover(sourceId = entry.item.key.sourceId, url = url),
            contentDescription = null,
            modifier = Modifier.alpha(strength).fillMaxSize(),
            shape = shape,
            onLoad = { isCoverDrawn = true },
        )
    }
}

@Composable
private fun BoxScope.CoverStateBadge(
    entry: CatalogEntry,
    isDuplicate: Boolean,
) {
    val placed = Modifier.align(Alignment.TopStart).coverBadgeOverhang()

    if (entry.isInLibrary) {
        TachiCoverLabel(text = stringResource(R.string.source_in_library), modifier = placed)
    } else if (isDuplicate) {
        TachiCoverLabel(text = stringResource(R.string.source_duplicate), isDuplicate = true, modifier = placed)
    }
}

@ReadOnlyComposable
@Composable
private fun Modifier.coverOutline(
    isShown: Boolean,
    isSelected: Boolean,
    shape: Shape,
): Modifier {
    val color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant

    return if (isShown) border(OutlineWidth, color, shape) else this
}
