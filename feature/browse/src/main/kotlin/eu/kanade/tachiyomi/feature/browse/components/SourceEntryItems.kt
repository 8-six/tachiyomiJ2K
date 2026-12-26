package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiCoverOverlay
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.cover.CoverImage
import eu.kanade.tachiyomi.core.ui.cover.CoverOrigins
import eu.kanade.tachiyomi.core.ui.cover.sourceCover
import eu.kanade.tachiyomi.core.ui.cover.tileCoverFlight
import eu.kanade.tachiyomi.core.ui.cover.tileSharedCover
import eu.kanade.tachiyomi.core.ui.cover.touchesSharedCover
import eu.kanade.tachiyomi.core.ui.cover.underCover
import eu.kanade.tachiyomi.domain.catalog.CatalogEntry
import eu.kanade.tachiyomi.domain.catalog.CatalogItem
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.state.SourceDisplay

// J2K's uniform cover is 15 wide by 22 tall, and it dims the cover of a work already in the library.
private const val COVER_ASPECT = 15f / 22f
private const val IN_LIBRARY_ALPHA = 0.34f
private const val TITLE_LINES = 2
private const val BEHIND_TITLE_LINES = 3

private val ItemPadding = 4.dp
private val OverlayPadding = 4.dp
private val ScrimTopPadding = 24.dp
private val OutlineWidth = 1.dp
private val ListCoverSize = 44.dp
private val ListMinHeight = 56.dp
private val ListHorizontalPadding = 16.dp
private val ListVerticalPadding = 6.dp
private val ListTextSpacing = 16.dp
private val BadgePadding = 4.dp

/** A result in J2K's compact or comfortable grid: the cover, the title, and the In library badge. */
@Suppress("ktlint:tachi:fixed-gap", "LongParameterList") // The scrim on a cover; two screens share this item.
@Composable
internal fun SourceGridItem(
    entry: CatalogEntry,
    display: SourceDisplay,
    onClick: (CatalogItem) -> Unit,
    onLongClick: (CatalogItem) -> Unit,
    modifier: Modifier = Modifier,
    isDuplicate: Boolean = false,
    coverOrigin: String = CoverOrigins.BROWSE,
) {
    Column(
        modifier =
            modifier
                .clip(MaterialTheme.shapes.large)
                .touchesSharedCover(work = entry.item.key, origin = coverOrigin)
                .entryClicks(entry = entry, isDuplicate = isDuplicate, onClick = onClick, onLongClick = onLongClick)
                .padding(scaled(ItemPadding)),
    ) {
        SourceCover(
            entry = entry,
            isDuplicate = isDuplicate,
            coverOrigin = coverOrigin,
            shape = MaterialTheme.shapes.medium,
            isOutlined = display.isOutlined,
            isTitleBehind = !display.isCompactGrid,
            modifier = Modifier.fillMaxWidth().aspectRatio(COVER_ASPECT),
        ) { over ->
            if (display.isCompactGrid) {
                Text(
                    text = entry.item.title,
                    style = MaterialTheme.typography.labelMedium.copy(shadow = TachiCoverOverlay.TextShadow),
                    color = TachiCoverOverlay.Text,
                    maxLines = TITLE_LINES,
                    overflow = TextOverflow.Ellipsis,
                    modifier =
                        Modifier
                            .align(Alignment.BottomStart)
                            .then(over)
                            .fillMaxWidth()
                            .background(TachiCoverOverlay.Scrim)
                            .padding(
                                start = OverlayPadding,
                                end = OverlayPadding,
                                bottom = OverlayPadding,
                                top = ScrimTopPadding,
                            ),
                )
            }
        }

        if (!display.isCompactGrid) {
            Text(
                text = entry.item.title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = TITLE_LINES,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = scaled(ItemPadding)),
            )
        }
    }
}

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
    coverOrigin: String = CoverOrigins.BROWSE,
) {
    val author = listOfNotNull(entry.item.author, entry.item.artist).distinct().joinToString()

    Row(
        modifier =
            modifier
                .heightIn(min = ListMinHeight)
                .touchesSharedCover(work = entry.item.key, origin = coverOrigin)
                .entryClicks(entry = entry, isDuplicate = isDuplicate, onClick = onClick, onLongClick = onLongClick)
                .padding(horizontal = scaled(ListHorizontalPadding), vertical = scaled(ListVerticalPadding)),
        horizontalArrangement = Arrangement.spacedBy(scaled(ListTextSpacing)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SourceCover(
            entry = entry,
            isDuplicate = isDuplicate,
            coverOrigin = coverOrigin,
            shape = MaterialTheme.shapes.small,
            isOutlined = display.isOutlined,
            isBadgeShown = false,
            isTitleBehind = false,
            modifier = Modifier.size(ListCoverSize),
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.item.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = TITLE_LINES,
                overflow = TextOverflow.Ellipsis,
            )

            if (author.isNotBlank()) {
                Text(
                    text = author,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        when {
            entry.isInLibrary -> CoverBadge(text = stringResource(R.string.source_in_library))
            isDuplicate -> CoverBadge(text = stringResource(R.string.source_duplicate), isDuplicate = true)
        }
    }
}

// The long press adds or removes, as in J2K; TalkBack offers it as a named action.
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Modifier.entryClicks(
    entry: CatalogEntry,
    isDuplicate: Boolean,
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
        stringResource(if (entry.isInLibrary) R.string.source_remove_from_library else R.string.source_add_to_library)
    val open = { onClick(entry.item) }
    val toggleLibrary = { onLongClick(entry.item) }

    return combinedClickable(onClick = open, onLongClick = toggleLibrary)
        .clearAndSetSemantics {
            contentDescription = description
            role = Role.Button
            onClick {
                open()
                true
            }

            onLongClick(label = longClickLabel) {
                toggleLibrary()
                true
            }
        }
}

@Suppress("LongParameterList") // The grid and the list share this cover with different parts shown.
@Composable
private fun SourceCover(
    entry: CatalogEntry,
    isDuplicate: Boolean,
    coverOrigin: String,
    shape: Shape,
    isOutlined: Boolean,
    isTitleBehind: Boolean,
    modifier: Modifier = Modifier,
    isBadgeShown: Boolean = true,
    overlay: @Composable BoxScope.(over: Modifier) -> Unit = {},
) {
    val flight = tileCoverFlight(work = entry.item.key, origin = coverOrigin, shape = shape)
    val isDimmed = entry.isInLibrary || isDuplicate
    val ground = MaterialTheme.colorScheme.surfaceContainerHigh

    Box(
        modifier =
            modifier
                .clip(shape)
                .background(if (flight.isMoving) Color.Transparent else ground)
                .coverOutline(isShown = isOutlined && !flight.isMoving, shape = shape),
    ) {
        CoverPicture(
            entry = entry,
            coverOrigin = coverOrigin,
            shape = shape,
            isTitleBehind = isTitleBehind && !flight.isMoving,
            // On the picture itself, so the cover that flies back is as dim as it lands.
            strength = if (isDimmed) IN_LIBRARY_ALPHA else 1f,
        )

        // Only on the way there: the header's picture is at full strength, and the dim leaves over it.
        val isVeiled = isDimmed && flight.isMoving && !flight.isReturning

        DimVeil(isShown = isVeiled, ground = ground, modifier = flight.overCover)

        overlay(flight.overCover)

        if (isBadgeShown) {
            CoverStateBadge(entry = entry, isDuplicate = isDuplicate, modifier = flight.over)
        }
    }
}

// The title stays readable behind a cover that is missing or still loading.
@Composable
private fun BoxScope.CoverPicture(
    entry: CatalogEntry,
    coverOrigin: String,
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
        val moving = Modifier.tileSharedCover(work = entry.item.key, origin = coverOrigin, shape = shape)

        CoverImage(
            model = sourceCover(sourceId = entry.item.key.sourceId, url = url),
            contentDescription = null,
            modifier = moving.alpha(strength).fillMaxSize(),
            shape = shape,
            onLoad = { isCoverDrawn = true },
        )
    }
}

@Composable
private fun BoxScope.CoverStateBadge(
    entry: CatalogEntry,
    isDuplicate: Boolean,
    modifier: Modifier = Modifier,
) {
    val placed = Modifier.align(Alignment.TopStart).padding(BadgePadding).then(modifier)

    if (entry.isInLibrary) {
        CoverBadge(text = stringResource(R.string.source_in_library), modifier = placed)
    } else if (isDuplicate) {
        CoverBadge(text = stringResource(R.string.source_duplicate), isDuplicate = true, modifier = placed)
    }
}

@ReadOnlyComposable
@Composable
private fun Modifier.coverOutline(
    isShown: Boolean,
    shape: Shape,
): Modifier = if (isShown) border(OutlineWidth, MaterialTheme.colorScheme.outlineVariant, shape) else this

@Composable
private fun BoxScope.DimVeil(
    isShown: Boolean,
    ground: Color,
    modifier: Modifier = Modifier,
) {
    if (isShown) {
        val veil = ground.copy(alpha = 1f - IN_LIBRARY_ALPHA)

        Box(modifier = Modifier.matchParentSize().then(modifier).background(veil))
    }
}

// J2K marks a duplicate with a dot; a labelled badge in the tertiary color reads apart from In library.
@Composable
private fun CoverBadge(
    text: String,
    modifier: Modifier = Modifier,
    isDuplicate: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraSmall,
        color = if (isDuplicate) colors.tertiary else colors.secondary,
        contentColor = if (isDuplicate) colors.onTertiary else colors.onSecondary,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = BadgePadding, vertical = 1.dp),
        )
    }
}
