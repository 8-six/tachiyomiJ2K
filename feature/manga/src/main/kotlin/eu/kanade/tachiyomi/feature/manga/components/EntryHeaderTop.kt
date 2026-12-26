package eu.kanade.tachiyomi.feature.manga.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.cover.fadesWithPage
import eu.kanade.tachiyomi.core.ui.cover.sharedCover
import eu.kanade.tachiyomi.domain.library.PublicationStatus
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.overlays.EntryCoverClipboard
import eu.kanade.tachiyomi.feature.manga.screens.EntryMerge
import eu.kanade.tachiyomi.feature.manga.screens.label
import eu.kanade.tachiyomi.feature.manga.state.EntryCover
import eu.kanade.tachiyomi.feature.manga.state.EntryHeader

const val ENTRY_COVER_TAG = "entry_cover"

/** The room between the toolbar and the header's cover and title. */
internal val EntryHeaderTopGap = 8.dp

private val CoverWidth = 100.dp
private val InfoIconSize = 16.dp
private val HeaderInfoTop = 8.dp
private const val COVER_RATIO = 2f / 3f

// J2K's backdrop: faint under a 20 px blur, fainter where Android has no blur, fading out over its lower part.
private const val BACKDROP_BLUR_PIXELS = 20f
private const val BACKDROP_ALPHA = 0.2f
private const val BACKDROP_ALPHA_SHARP = 0.1f
private val BackdropFadeHeight = 150.dp
private const val TITLE_LINES = 4

/**
 * The top of J2K's header: the cover over a blurred copy of itself, with the title, the author line, the status and the
 * source beside it.
 */
@Suppress("LongParameterList") // The cover, the accent and the text taps are separate stable callbacks.
@Composable
internal fun EntryHeaderTop(
    title: String,
    header: EntryHeader,
    cover: EntryCoverActions,
    modifier: Modifier = Modifier,
    onGlobalSearch: (String) -> Unit = {},
    /** The room of the bar over the header: the backdrop runs under it and the cover starts below. */
    topSpace: PaddingValues = PaddingValues(),
    /** The stored work is still being read, so what it does not have yet is not called missing. */
    isLoading: Boolean = false,
    /** Where the title ends, in pixels from the header's top, each time it is placed. */
    onTitlePlace: (bottom: Int) -> Unit = {},
    merge: EntryMerge? = null,
) {
    val model = header.cover?.model
    var top by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val titlePlace =
        Modifier.onGloballyPositioned { placed ->
            top?.takeIf { it.isAttached }?.let { origin ->
                onTitlePlace(origin.localPositionOf(placed, Offset(x = 0f, y = placed.size.height.toFloat())).y.toInt())
            }
        }

    Box(modifier = modifier.fillMaxWidth().onPlaced { coordinates -> top = coordinates }) {
        if (model != null) Backdrop(model = model, modifier = Modifier.matchParentSize())

        // The text starts a little under the cover's top, 12 dp from its side.
        Row(
            modifier =
                Modifier.padding(
                    topSpace +
                        PaddingValues(
                            start = LocalTachiSpacing.current.scaled(16.dp),
                            end = LocalTachiSpacing.current.scaled(16.dp),
                            top = LocalTachiSpacing.current.scaled(EntryHeaderTopGap),
                            bottom = LocalTachiSpacing.current.scaled(8.dp),
                        ),
                ),
        ) {
            CoverCard(cover = header.cover, title = title, actions = cover)
            HeaderInfo(
                title = title,
                header = header,
                isLoading = isLoading,
                onGlobalSearch = onGlobalSearch,
                titleModifier = titlePlace,
                merge = merge,
                modifier =
                    Modifier.weight(1f).padding(
                        start = LocalTachiSpacing.current.scaled(12.dp),
                        top = LocalTachiSpacing.current.scaled(HeaderInfoTop),
                    ),
            )
        }
    }
}

@Composable
private fun Backdrop(
    model: Any,
    modifier: Modifier = Modifier,
) {
    val surface = MaterialTheme.colorScheme.surface
    val blur = with(LocalDensity.current) { BACKDROP_BLUR_PIXELS.toDp() }
    val alpha = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) BACKDROP_ALPHA else BACKDROP_ALPHA_SHARP

    Box(modifier = modifier) {
        EntryCoverArt(
            model = model,
            modifier = Modifier.matchParentSize().blur(blur).alpha(alpha),
            isBackdrop = true,
        )
        Box(
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(BackdropFadeHeight)
                    .background(Brush.verticalGradient(listOf(surface.copy(alpha = 0f), surface))),
        )
    }
}

@Composable
private fun CoverCard(
    cover: EntryCover?,
    title: String,
    actions: EntryCoverActions,
) {
    val description = stringResource(R.string.entry_cover_of, title)
    var isMenuOpen by remember { mutableStateOf(false) }
    val model = cover?.model
    val origin = LocalCoverOrigin.current
    val shape = MaterialTheme.shapes.medium
    val shared =
        if (cover == null) Modifier else Modifier.sharedCover(work = cover.key, origin = origin, shape = shape)

    Box {
        // Its shadow fades with it, or it stays behind as a frame while the page fades for the reader.
        Surface(
            shape = shape,
            shadowElevation = 4.dp,
            modifier =
                shared
                    .fadesWithPage()
                    .width(CoverWidth)
                    .aspectRatio(COVER_RATIO)
                    .semantics { contentDescription = description }
                    .testTag(ENTRY_COVER_TAG)
                    .combinedClickable(
                        enabled = model != null,
                        onClickLabel = stringResource(R.string.entry_cover_open),
                        onLongClickLabel = stringResource(R.string.entry_cover_options),
                        onLongClick = { isMenuOpen = true },
                        role = Role.Image,
                        onClick = actions.onOpen,
                    ),
        ) {
            EntryCoverArt(
                model = model,
                modifier = Modifier.coverViewerSource(isReduced = LocalReduceMotion.current),
                onAccent = actions.onAccent,
                isAccentSource = true,
                work = cover?.key,
            )
        }

        CoverMenu(isOpen = isMenuOpen, actions = actions, onDismiss = { isMenuOpen = false })
    }
}

// J2K's long press: copy always, paste for a library work while the clipboard holds a picture.
@Composable
internal fun CoverMenu(
    isOpen: Boolean,
    actions: EntryCoverActions,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val hasPicture = remember(isOpen) { isOpen && EntryCoverClipboard.hasPicture(context) }

    TachiDropdownMenu(expanded = isOpen, onDismissRequest = onDismiss) {
        TachiMenuItem(
            text = { Text(stringResource(R.string.entry_cover_copy)) },
            leadingIcon = { Icon(painterResource(R.drawable.ic_content_copy_24dp), contentDescription = null) },
            onClick = {
                onDismiss()
                actions.onCopy()
            },
        )

        if (hasPicture && actions.onPaste != null) {
            TachiMenuItem(
                text = { Text(stringResource(R.string.entry_cover_paste)) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_content_paste_24dp), contentDescription = null) },
                onClick = {
                    onDismiss()
                    EntryCoverClipboard.picture(context)?.let(actions.onPaste)
                },
            )
        }
    }
}

@Suppress("LongParameterList") // The header's text and its callbacks.
@Composable
private fun HeaderInfo(
    title: String,
    header: EntryHeader,
    isLoading: Boolean,
    onGlobalSearch: (String) -> Unit,
    modifier: Modifier = Modifier,
    titleModifier: Modifier = Modifier,
    merge: EntryMerge? = null,
) {
    // J2K's spacing: the author right under the title, a little room over the status.
    Column(modifier = modifier) {
        EntryTextActions(
            text = title,
            copiedLabel = R.string.entry_text_title,
            onGlobalSearch = onGlobalSearch,
        ) { taps ->
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                maxLines = TITLE_LINES,
                overflow = TextOverflow.Ellipsis,
                modifier = taps.then(titleModifier),
            )
        }

        header.author?.let { author ->
            EntryTextActions(
                text = author,
                copiedLabel = R.string.entry_text_author,
                onGlobalSearch = onGlobalSearch,
            ) { taps ->
                InfoLine(icon = painterResource(R.drawable.ic_person_outline_24dp), text = author, modifier = taps)
            }
        }

        if (header.status != PublicationStatus.UNKNOWN) {
            InfoLine(
                icon = statusIcon(header.status),
                text = stringResource(header.status.label),
                modifier = Modifier.padding(top = LocalTachiSpacing.current.scaled(4.dp)),
            )
        }

        if (merge != null && merge.sourceNames.isNotEmpty()) {
            MergedSourceNames(merge = merge)
        } else if (!isLoading) {
            InfoLine(
                icon = painterResource(R.drawable.ic_source_24dp),
                text = header.sourceName ?: stringResource(R.string.entry_source_missing),
                modifier = Modifier.padding(top = LocalTachiSpacing.current.scaled(4.dp)),
            )
        }
    }
}

// Where a merged work comes from, which a tap opens to change.
@Composable
private fun MergedSourceNames(merge: EntryMerge) {
    val margin = LocalTachiSpacing.current.scaled(4.dp)
    val label = stringResource(R.string.entry_merged_sources)

    InfoLine(
        icon = painterResource(R.drawable.ic_call_merge_24dp),
        text = merge.sourceNames,
        modifier =
            Modifier
                .clip(MaterialTheme.shapes.extraSmall)
                .clickable(onClickLabel = label, role = Role.Button, onClick = merge.onClick)
                .padding(vertical = margin),
    )
}

@Composable
private fun InfoLine(
    icon: Painter,
    text: String,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painter = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(InfoIconSize),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = scaled(6.dp)),
        )
    }
}

// The icons 8SIX's J2K puts before the status line.
@Composable
private fun statusIcon(status: PublicationStatus): Painter =
    when (status) {
        PublicationStatus.ONGOING -> painterResource(R.drawable.ic_schedule_24dp)
        PublicationStatus.COMPLETED -> painterResource(R.drawable.ic_done_all_24dp)
        PublicationStatus.LICENSED -> painterResource(R.drawable.ic_attach_money_24dp)
        PublicationStatus.PUBLISHING_FINISHED -> rememberVectorPainter(Icons.Filled.Check)
        PublicationStatus.CANCELLED -> rememberVectorPainter(Icons.Filled.Close)
        PublicationStatus.ON_HIATUS -> painterResource(R.drawable.ic_pause_24dp)
        PublicationStatus.UNKNOWN -> painterResource(R.drawable.ic_block_24dp)
    }
