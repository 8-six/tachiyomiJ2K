package eu.kanade.tachiyomi.feature.manga.overlays

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.core.animateDp
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.ui.components.ImageZoom
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.zoomable
import eu.kanade.tachiyomi.core.ui.cover.coverCacheKey
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.components.COVER_VIEWER_ELEMENT
import eu.kanade.tachiyomi.feature.manga.components.CoverMenu
import eu.kanade.tachiyomi.feature.manga.components.EntryCoverActions
import eu.kanade.tachiyomi.feature.manga.components.LocalCoverViewerLink
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val ENTRY_COVER_VIEWER_TAG = "entry_cover_viewer"

private const val SCRIM_ALPHA = 0.92f

private const val PERCENT = 100

private const val COVER_RATIO = 2f / 3f

// The header cover's corner, the theme's medium shape.
private val HeaderCorner = 12.dp

/** J2K's tap on the cover: the whole cover over a dark scrim; a tap anywhere, back or the close button leaves. */
@Composable
internal fun AnimatedVisibilityScope.EntryCoverViewer(
    model: Any,
    title: String,
    onDismiss: () -> Unit,
    /** Picks another picture for the cover; null for a work outside the library. */
    onReplace: (() -> Unit)? = null,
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
                    .background(Color.Black.copy(alpha = SCRIM_ALPHA))
                    .testTag(ENTRY_COVER_VIEWER_TAG)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
        ) {
            ViewerPicture(
                model = model,
                title = title,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .safeDrawingPadding()
                        .padding(16.dp)
                        .zoomable(zoom = zoom, onTap = onDismiss, onLongPress = { isMenuOpen = true })
                        .semantics {
                            stateDescription = zoomLabel
                            onLongClick(label = optionsLabel) {
                                isMenuOpen = true
                                true
                            }
                        },
            )

            // J2K's long press on the full cover: copy, and paste for a library work.
            Box(modifier = Modifier.align(Alignment.Center)) {
                CoverMenu(isOpen = isMenuOpen, actions = actions, onDismiss = { isMenuOpen = false })
            }

            ViewerButtons(model = model, title = title, onDismiss = onDismiss, onReplace = onReplace, focus = focus)
        }
    }
}

@Composable
private fun BoxScope.ViewerButtons(
    model: Any,
    title: String,
    onDismiss: () -> Unit,
    onReplace: (() -> Unit)?,
    focus: FocusRequester,
) {
    CoverActions(
        model = model,
        title = title,
        onReplace = onReplace,
        modifier = Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(16.dp),
    )

    TachiIconButton(
        icon = Icons.Filled.Close,
        contentDescription = stringResource(R.string.entry_close),
        onClick = onDismiss,
        modifier =
            Modifier
                .align(Alignment.TopEnd)
                .safeDrawingPadding()
                .padding(8.dp)
                .focusRequester(focus),
    )
}

// The picture at its own shape, so the move from the header ends exactly on it. Its corners, rounded in the header,
// straighten on the way.
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun AnimatedVisibilityScope.ViewerPicture(
    model: Any,
    title: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalPlatformContext.current
    val link = LocalCoverViewerLink.current
    val isReduced = LocalReduceMotion.current
    var ratio by remember(model) { mutableFloatStateOf(COVER_RATIO) }
    val corner =
        transition.animateDp(label = "corner") { state ->
            if (state == EnterExitState.Visible) 0.dp else HeaderCorner
        }

    val request =
        remember(key1 = context, key2 = model) {
            ImageRequest
                .Builder(context)
                .data(model)
                .placeholderMemoryCacheKey(coverCacheKey(model))
                .build()
        }

    val moving =
        if (link == null || isReduced) {
            Modifier
        } else {
            with(link.transition) {
                Modifier.sharedElement(
                    sharedContentState = rememberSharedContentState(COVER_VIEWER_ELEMENT),
                    animatedVisibilityScope = this@ViewerPicture,
                )
            }
        }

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
                moving.aspectRatio(ratio).graphicsLayer {
                    shape = RoundedCornerShape(corner.value)
                    clip = true
                },
        )
    }
}

// J2K's full cover offers save, share and replace; the result shows as a toast since the dialog covers the snackbar.
@Composable
private fun CoverActions(
    model: Any,
    title: String,
    onReplace: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val saved = stringResource(R.string.entry_cover_saved)
    val failed = stringResource(R.string.entry_cover_save_failed)

    FlowRow(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
        FilledTonalButton(
            onClick = {
                scope.launch {
                    // Closing the viewer must not stop a save the user asked for.
                    val isSaved =
                        withContext(NonCancellable) {
                            EntryCoverExport.save(context = context, model = model, title = title)
                        }

                    Toast.makeText(context, if (isSaved) saved else failed, Toast.LENGTH_SHORT).show()
                }
            },
        ) {
            Icon(painter = painterResource(R.drawable.ic_file_download_24dp), contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.entry_cover_save))
        }

        FilledTonalButton(
            onClick = {
                scope.launch {
                    if (!EntryCoverExport.share(context = context, model = model, title = title)) {
                        Toast.makeText(context, failed, Toast.LENGTH_SHORT).show()
                    }
                }
            },
        ) {
            Icon(imageVector = Icons.Filled.Share, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.entry_cover_share))
        }

        onReplace?.let { replace ->
            FilledTonalButton(onClick = replace) {
                Icon(painter = painterResource(R.drawable.ic_add_photo_24dp), contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.entry_cover_replace))
            }
        }
    }
}
