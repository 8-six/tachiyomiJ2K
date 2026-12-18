package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import coil3.compose.AsyncImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiCoverOverlay
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.cover.CustomCover
import eu.kanade.tachiyomi.domain.library.LibraryBadge
import eu.kanade.tachiyomi.domain.library.LibraryDownloadBadge
import eu.kanade.tachiyomi.domain.library.LibraryUnreadBadge
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryEntryItem
import eu.kanade.tachiyomi.feature.library.state.LibraryLayout

/** The J2K uniform cover, 15 wide by 22 tall. */
internal const val UNIFORM_COVER_ASPECT = 15f / 22f

private const val MIN_COVER_ASPECT = 0.3f
private const val MAX_COVER_ASPECT = 1.5f
private const val COMPACT_AUTHOR_ALPHA = 0.7f
private const val COMPACT_AUTHOR_SIZE = 0.85f
private const val COMPACT_TITLE_LINES = 2
private const val COMPACT_TITLE_WITH_AUTHOR_LINES = 3
private const val BEHIND_TITLE_LINES = 3
private const val COMFORTABLE_TITLE_LINES = 2

private val ItemPadding = 4.dp
private val OverlayPadding = 4.dp
private val CompactTitlePadding = 8.dp
private val ScrimTopPadding = 24.dp
private val OutlineWidth = 1.dp
private val BadgeInsetStart = 3.dp
private val BadgeInsetTop = 3.dp
private val SubtitleSpacing = 2.dp

/**
 * One entry of the library grid in the J2K compact, comfortable or cover-only style. The title
 * sits behind the cover while it loads, so an entry without a cover still shows its name.
 */
@Suppress("LongParameterList") // Entry, layout, clicks and cover shape are separate stable inputs.
@Composable
internal fun LibraryGridItem(
    entry: LibraryEntryItem,
    layout: LibraryLayout,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    coverAspectRatio: Float = UNIFORM_COVER_ASPECT,
    isOutlined: Boolean = true,
    isAuthorShown: Boolean = false,
    isSelected: Boolean = false,
    isStartReadingShown: Boolean = false,
    onStartReading: () -> Unit = {},
) {
    val description = libraryEntryDescription(entry)
    val corner = MaterialTheme.shapes.medium
    val author = entry.authorText()
    // A picked tile sits in a soft secondary container frame, as in J2K.
    val frameColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "selection frame",
    )
    val frame = Modifier.background(frameColor, MaterialTheme.shapes.large)
    val isPlayShown = isStartReadingShown && entry.unreadCount > 0 && !isSelected

    // No clip on the column: it would round off the badge, which reaches past the cover's corner.
    Column(
        modifier =
            modifier
                .then(frame)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .padding(ItemPadding)
                .clearAndSetSemantics {
                    contentDescription = description
                    role = Role.Button
                    selected = isSelected
                },
    ) {
        LibraryCover(
            entry = entry,
            shape = corner,
            isOutlined = isOutlined || isSelected,
            isSelected = isSelected,
            isBehindTitleShown = layout != LibraryLayout.COMPACT_GRID,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(
                        coverAspectRatio.coerceIn(minimumValue = MIN_COVER_ASPECT, maximumValue = MAX_COVER_ASPECT),
                    ),
        ) {
            GridCoverOverlay(
                entry = entry,
                layout = layout,
                author = author.takeIf { isAuthorShown },
                isSelected = isSelected,
                isPlayShown = isPlayShown,
                onStartReading = onStartReading,
            )
        }

        if (layout == LibraryLayout.COMFORTABLE_GRID) {
            ComfortableText(title = entry.title, author = author)
        }
    }
}

// What sits over the cover: the compact title, the selection check and the start reading button.
@Suppress("LongParameterList") // Each part of the overlay has its own input.
@Composable
private fun BoxScope.GridCoverOverlay(
    entry: LibraryEntryItem,
    layout: LibraryLayout,
    author: String?,
    isSelected: Boolean,
    isPlayShown: Boolean,
    onStartReading: () -> Unit,
) {
    if (layout == LibraryLayout.COMPACT_GRID) {
        CompactTitle(
            title = entry.title,
            author = author,
            modifier =
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(end = if (isPlayShown) StartReadingClearance else 0.dp),
        )
    }

    val checkProgress by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "selection check",
    )

    if (checkProgress > 0f) {
        Box(
            modifier =
                Modifier.matchParentSize().graphicsLayer {
                    alpha = checkProgress.coerceIn(minimumValue = 0f, maximumValue = 1f)
                    scaleX = checkProgress
                    scaleY = checkProgress
                },
        ) {
            LibrarySelectedCheck()
        }
    }

    StartReadingButton(isVisible = isPlayShown, onClick = onStartReading)
}

private val StartReadingClearance = 44.dp
private val StartReadingSize = 36.dp

// J2K's play button on the cover. For now it opens the entry, like a tap on the cover does.
@Composable
private fun BoxScope.StartReadingButton(
    isVisible: Boolean,
    onClick: () -> Unit,
) {
    AnimatedVisibility(
        visible = isVisible,
        modifier = Modifier.align(Alignment.BottomEnd),
        enter = scaleIn(MaterialTheme.motionScheme.fastSpatialSpec()) + fadeIn(),
        exit = scaleOut(MaterialTheme.motionScheme.fastSpatialSpec()) + fadeOut(),
    ) {
        Box(
            modifier = Modifier.size(TachiTokens.TouchTarget).clickable(role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier =
                    Modifier
                        .size(StartReadingSize)
                        .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = stringResource(R.string.library_start_reading),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun ComfortableText(
    title: String,
    author: String?,
) {
    Layout(
        content = {
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = COMFORTABLE_TITLE_LINES,
                overflow = TextOverflow.Ellipsis,
            )

            if (author != null) {
                Text(
                    text = author,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        modifier = Modifier.padding(top = ItemPadding, start = SubtitleSpacing, end = SubtitleSpacing),
    ) { measurables, constraints ->
        // As in J2K, the author shows only when the title fits on one line; the baselines tell
        // that without a second composition.
        val loose = constraints.copy(minHeight = 0)
        val titlePlaceable = measurables.first().measure(loose)
        val isOneLine = titlePlaceable[FirstBaseline] == titlePlaceable[LastBaseline]
        val authorPlaceable = measurables.getOrNull(1)?.takeIf { isOneLine }?.measure(loose)
        val height = titlePlaceable.height + (authorPlaceable?.height ?: 0)

        layout(constraints.maxWidth, height) {
            titlePlaceable.place(x = 0, y = 0)
            authorPlaceable?.place(x = 0, y = titlePlaceable.height)
        }
    }
}

@Suppress("LongParameterList") // The grid and the list share this cover with different parts shown.
@Composable
internal fun LibraryCover(
    entry: LibraryEntryItem,
    shape: Shape,
    modifier: Modifier = Modifier,
    isOutlined: Boolean = true,
    isBehindTitleShown: Boolean = true,
    isBadgeShown: Boolean = true,
    isSelected: Boolean = false,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    val outline =
        if (isOutlined) {
            val color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant

            Modifier.border(OutlineWidth, color, shape)
        } else {
            Modifier
        }

    Box(modifier = modifier) {
        Box(
            modifier =
                Modifier
                    .matchParentSize()
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .then(outline),
        ) {
            if (isBehindTitleShown) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = BEHIND_TITLE_LINES,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.Center).padding(OverlayPadding),
                )
            }

            val cover = coverModel(entry)

            if (cover != null) {
                AsyncImage(
                    model = cover,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            overlay()
        }

        // As in J2K, the badge sits on the cover's corner and reaches a little past it.
        if (isBadgeShown) {
            LibraryCoverBadge(
                badge = entry.badge,
                modifier = Modifier.align(Alignment.TopStart).offset(x = -BadgeInsetStart, y = -BadgeInsetTop),
            )
        }
    }
}

@Composable
private fun CompactTitle(
    title: String,
    author: String?,
    modifier: Modifier = Modifier,
) {
    val text =
        buildAnnotatedString {
            append(title)

            if (author != null) {
                append('\n')
                withStyle(
                    SpanStyle(
                        color = TachiCoverOverlay.Text.copy(alpha = COMPACT_AUTHOR_ALPHA),
                        fontSize = COMPACT_AUTHOR_SIZE.em,
                    ),
                ) {
                    append(author)
                }
            }
        }

    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(shadow = TachiCoverOverlay.TextShadow),
        color = TachiCoverOverlay.Text,
        maxLines = if (author == null) COMPACT_TITLE_LINES else COMPACT_TITLE_WITH_AUTHOR_LINES,
        overflow = TextOverflow.Ellipsis,
        modifier =
            modifier
                .fillMaxWidth()
                .background(TachiCoverOverlay.Scrim)
                .padding(
                    start = CompactTitlePadding,
                    end = CompactTitlePadding,
                    bottom = CompactTitlePadding,
                    top = ScrimTopPadding,
                ),
    )
}

/** Width-to-height ratio of an entry's cover: the J2K uniform cover, or its own when the grid is staggered. */
internal fun coverAspectRatio(
    storedRatio: Float?,
    isUniform: Boolean,
): Float =
    if (isUniform || storedRatio == null || storedRatio <= 0f) {
        UNIFORM_COVER_ASPECT
    } else {
        (1f / storedRatio).coerceIn(minimumValue = MIN_COVER_ASPECT, maximumValue = MAX_COVER_ASPECT)
    }

internal fun previewEntry(
    title: String,
    unread: Int = 0,
    downloads: Int = 0,
): LibraryEntryItem =
    LibraryEntryItem(
        id = title.hashCode().toLong(),
        key = WorkKey(sourceId = 1L, path = "/$title"),
        title = title,
        kind = MediaKind.MANGA,
        author = "Tsubasa Yamaguchi",
        unreadCount = unread,
        badge =
            LibraryBadge(
                unread = if (unread > 0) LibraryUnreadBadge.Count(unread) else LibraryUnreadBadge.Hidden,
                download = if (downloads > 0) LibraryDownloadBadge.Count(downloads) else LibraryDownloadBadge.Hidden,
                languageTag = null,
            ),
    )

@Preview(widthDp = 140)
@Composable
private fun CompactGridItemPreview() {
    TachiTheme(dynamicColor = false) {
        LibraryGridItem(
            entry = previewEntry(title = "Blue Period", unread = 12, downloads = 3),
            layout = LibraryLayout.COMPACT_GRID,
            onClick = {},
            isAuthorShown = true,
        )
    }
}

@Preview(widthDp = 140)
@Composable
private fun ComfortableGridItemPreview() {
    TachiTheme(dynamicColor = false) {
        LibraryGridItem(
            entry = previewEntry(title = "Blue Period", unread = 4),
            layout = LibraryLayout.COMFORTABLE_GRID,
            onClick = {},
            isAuthorShown = true,
        )
    }
}

// The user's own cover wins over the source thumbnail, as J2K shows it.
internal fun coverModel(entry: LibraryEntryItem): Any? =
    if (entry.hasCustomCover) CustomCover(key = entry.key, revision = entry.customCoverRevision) else entry.coverUrl
