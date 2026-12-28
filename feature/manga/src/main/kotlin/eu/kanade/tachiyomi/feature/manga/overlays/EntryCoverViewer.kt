package eu.kanade.tachiyomi.feature.manga.overlays

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.util.lerp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.size.Size
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiAppearance
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeCorners
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.ImageZoom
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.zoomable
import eu.kanade.tachiyomi.core.ui.cover.coverCacheKey
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.components.CoverMenu
import eu.kanade.tachiyomi.feature.manga.components.CoverViewerLink
import eu.kanade.tachiyomi.feature.manga.components.EntryCoverActions
import eu.kanade.tachiyomi.feature.manga.components.LocalCoverViewerLink
import kotlin.math.roundToInt
import eu.kanade.tachiyomi.core.ui.R as UiR

const val ENTRY_COVER_VIEWER_TAG = "entry_cover_viewer"
const val ENTRY_COVER_PICTURE_TAG = "entry_cover_picture"

private const val SCRIM_ALPHA = 0.92f

private const val PERCENT = 100

private const val COVER_RATIO = 2f / 3f

// The header cover's corner keeps the theme's medium shape at the default corner style.
private val HeaderCorner = 12.dp

internal fun headerCornerRadius(corners: ThemeCorners): Dp = HeaderCorner * corners.scale

/** J2K's tap on the cover: the whole cover over a dark scrim; a tap anywhere, back or the close button leaves. */
@Composable
internal fun EntryCoverViewer(
    model: Any,
    title: String,
    onDismiss: () -> Unit,
    /** Null for a work outside the library, which keeps the source's cover. */
    replacing: EntryCoverReplacing? = null,
    actions: EntryCoverActions = EntryCoverActions(),
) {
    // As J2K's full cover, it zooms; a single tap on it still closes.
    val zoom = remember(model) { mutableStateOf(ImageZoom()) }
    val zoomLabel = stringResource(R.string.entry_cover_zoom_level, (zoom.value.scale * PERCENT).toInt())

    var isMenuOpen by remember { mutableStateOf(false) }
    val optionsLabel = stringResource(R.string.entry_cover_options)

    val focus = remember { FocusRequester() }
    val paneLabel = stringResource(R.string.entry_cover_of, title)

    // Focus moves into the cover as it opens, as into a dialog.
    SideEffect(focus) { focus.requestFocus() }

    Box(
        modifier = Modifier.fillMaxSize().semantics { paneTitle = paneLabel },
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .testTag(ENTRY_COVER_VIEWER_TAG)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
        ) {
            val link = LocalCoverViewerLink.current
            val fading = Modifier.graphicsLayer { alpha = link.shownAlpha() }

            Box(modifier = fading.fillMaxSize().background(Color.Black.copy(alpha = SCRIM_ALPHA)))

            PictureOverPanel(
                picture = {
                    ViewerPicture(
                        model = model,
                        title = title,
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .zoomable(zoom = zoom, onTap = onDismiss, onLongPress = { isMenuOpen = true })
                                .semantics {
                                    stateDescription = zoomLabel
                                    onLongClick(label = optionsLabel) {
                                        isMenuOpen = true
                                        true
                                    }
                                },
                    )
                },
                panel = {
                    EntryCoverPanel(model = model, title = title, replacing = replacing, modifier = fading)
                },
            )

            Box(modifier = fading.fillMaxSize()) {
                // J2K's long press on the full cover: copy, and paste for a library work.
                Box(modifier = Modifier.align(Alignment.Center)) {
                    CoverMenu(isOpen = isMenuOpen, actions = actions, onDismiss = { isMenuOpen = false })
                }

                CloseButton(onDismiss = onDismiss, focus = focus)
            }
        }
    }
}

// The panel under the picture, or beside it on a window wider than high. One layout for both, so a turn of the phone
// keeps the zoom and the strip where they were.
@Composable
private fun PictureOverPanel(
    picture: @Composable () -> Unit,
    panel: @Composable () -> Unit,
) {
    Layout(
        contents = listOf(picture, panel),
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(scaled(16.dp)),
    ) { (pictures, panels), constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val gap = 16.dp.roundToPx()
        val isWide = width > height
        val under =
            panels.first().measure(
                Constraints(maxWidth = if (isWide) (width - gap) / 2 else width, maxHeight = height),
            )
        val shown =
            pictures.first().measure(
                if (isWide) {
                    Constraints.fixed(width = width - gap - under.width, height = height)
                } else {
                    Constraints.fixed(width = width, height = (height - gap - under.height).coerceAtLeast(0))
                },
            )

        layout(width = width, height = height) {
            shown.place(x = 0, y = 0)

            if (isWide) {
                under.place(x = shown.width + gap, y = (height - under.height) / 2)
            } else {
                under.place(x = (width - under.width) / 2, y = height - under.height)
            }
        }
    }
}

@Composable
private fun BoxScope.CloseButton(
    onDismiss: () -> Unit,
    focus: FocusRequester,
) {
    // On the same container as the actions: bare, it is lost on the scrim in the light theme.
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSecondaryContainer) {
        TachiIconButton(
            icon = Icons.Filled.Close,
            contentDescription = stringResource(UiR.string.ui_close),
            onClick = onDismiss,
            modifier =
                Modifier
                    .align(Alignment.TopEnd)
                    .safeDrawingPadding()
                    .padding(scaled(8.dp))
                    .background(color = MaterialTheme.colorScheme.secondaryContainer, shape = CircleShape)
                    .focusRequester(focus),
        )
    }
}

// The picture at its own shape. It grows out of the header's cover and returns to it, its corners straightening on
// the way; with animations off it only fades.
@Composable
private fun ViewerPicture(
    model: Any,
    title: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalPlatformContext.current
    val link = LocalCoverViewerLink.current
    val isReduced = LocalReduceMotion.current
    var ratio by remember(model) { mutableFloatStateOf(COVER_RATIO) }
    // Its own size, not the one it is first laid out at, which is the header cover's.
    val request =
        remember(key1 = context, key2 = model) {
            ImageRequest
                .Builder(context)
                .data(model)
                .size(Size.ORIGINAL)
                .placeholderMemoryCacheKey(coverCacheKey(model))
                .build()
        }

    val isMoving = link != null && !isReduced
    val headerCorner = headerCornerRadius(LocalTachiAppearance.current.corners)
    val shown =
        if (isMoving) Modifier else Modifier.graphicsLayer { alpha = link.shownAlpha() }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        AsyncImage(
            model = request,
            contentDescription = stringResource(R.string.entry_cover_of, title),
            contentScale = ContentScale.Crop,
            onSuccess = { success ->
                val image = success.result.image

                if (image.width > 0 && image.height > 0) ratio = image.width.toFloat() / image.height
            },
            modifier =
                shown
                    .aspectRatio(ratio)
                    .movedFrom(start = { link?.headerBounds.takeIf { isMoving } }, progress = { link.shownFraction() })
                    .testTag(ENTRY_COVER_PICTURE_TAG)
                    .graphicsLayer {
                        val round = if (isMoving) 1f - link.shownAlpha() else 0f

                        shape = RoundedCornerShape(headerCorner * round)
                        clip = true
                    },
        )
    }
}

// How far out of the header the cover is; all the way where no page holds one.
private fun CoverViewerLink?.shownFraction(): Float = this?.run { shown.value } ?: 1f

// A spring runs past its ends; an alpha or a share of the corner must not.
private fun CoverViewerLink?.shownAlpha(): Float = shownFraction().coerceIn(minimumValue = 0f, maximumValue = 1f)

// Lays the picture out between [start], a place on the page, and its own place, by [progress].
private fun Modifier.movedFrom(
    start: () -> Rect?,
    progress: () -> Float,
): Modifier =
    layout { measurable, constraints ->
        val from = start()
        val fraction = progress()
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val moving =
            if (from == null) {
                constraints
            } else {
                Constraints.fixed(
                    width =
                        lerp(start = from.width, stop = width.toFloat(), fraction = fraction)
                            .roundToInt()
                            .coerceAtLeast(0),
                    height =
                        lerp(start = from.height, stop = height.toFloat(), fraction = fraction)
                            .roundToInt()
                            .coerceAtLeast(0),
                )
            }

        val placeable = measurable.measure(moving)

        layout(width = width, height = height) {
            val here = coordinates?.positionInRoot()
            val offset = if (from == null || here == null) Offset.Zero else (from.topLeft - here) * (1f - fraction)

            placeable.place(offset.round())
        }
    }
