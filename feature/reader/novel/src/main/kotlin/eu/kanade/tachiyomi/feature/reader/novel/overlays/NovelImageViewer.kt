package eu.kanade.tachiyomi.feature.reader.novel.overlays

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.feature.reader.novel.R
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelImageZoom
import eu.kanade.tachiyomi.feature.reader.novel.state.toggled
import eu.kanade.tachiyomi.feature.reader.novel.state.transformed

const val NOVEL_IMAGE_VIEWER_TAG = "novel_image_viewer"

// Zoomed in, an illustration may show more detail than the screen; it is decoded at most this many pixels a side.
private const val ZOOM_DETAIL = 2
private const val MAX_DECODED_SIDE = 3_072

/**
 * An illustration on its own over the reader: pinch or double tap to zoom, drag to move it while zoomed. It is decoded
 * by Coil off the main thread, at most twice the window's longer side.
 */
@Composable
internal fun NovelImageViewer(
    source: String,
    description: String?,
    onDismiss: () -> Unit,
    onExport: (isShare: Boolean) -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        NovelImageViewerContent(
            source = source,
            description = description,
            onDismiss = onDismiss,
            onExport = onExport,
        )
    }
}

@Composable
internal fun NovelImageViewerContent(
    source: String,
    description: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onExport: (isShare: Boolean) -> Unit = {},
) {
    val request = rememberDetailRequest(source)
    var zoom by remember(source) { mutableStateOf(NovelImageZoom()) }
    val zoomLabel = stringResource(R.string.novel_reader_zoom_level, (zoom.scale * PERCENT).toInt())

    val doubleTapping =
        Modifier.pointerInput(Unit) {
            detectTapGestures(onDoubleTap = { at -> zoom = zoom.toggled(at = at, size = size.toSize()) })
        }

    val zooming =
        doubleTapping.pointerInput(Unit) {
            detectTransformGestures { centroid, pan, change, _ ->
                zoom = zoom.transformed(centroid = centroid, pan = pan, zoom = change, size = size.toSize())
            }
        }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim)
                .testTag(NOVEL_IMAGE_VIEWER_TAG),
    ) {
        AsyncImage(
            model = request,
            contentDescription = description,
            contentScale = ContentScale.Fit,
            modifier =
                Modifier
                    .fillMaxSize()
                    .semantics { stateDescription = zoomLabel }
                    .then(zooming)
                    .graphicsLayer {
                        scaleX = zoom.scale
                        scaleY = zoom.scale
                        translationX = zoom.offset.x
                        translationY = zoom.offset.y
                    },
        )
        ExportButtons(
            onExport = onExport,
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .safeDrawingPadding()
                    .padding(LocalTachiSpacing.current.small),
        )
        FilledTonalIconButton(
            onClick = onDismiss,
            modifier =
                Modifier
                    .align(Alignment.TopEnd)
                    .safeDrawingPadding()
                    .padding(LocalTachiSpacing.current.small),
        ) {
            Icon(imageVector = Icons.Filled.Close, contentDescription = stringResource(R.string.novel_reader_close))
        }
    }
}

private const val PERCENT = 100

@Composable
private fun ExportButtons(
    onExport: (isShare: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.medium)) {
        FilledTonalButton(onClick = { onExport(false) }) { Text(stringResource(R.string.novel_reader_save_image)) }
        FilledTonalButton(onClick = { onExport(true) }) { Text(stringResource(R.string.novel_reader_share_image)) }
    }
}

// Decoded at twice the screen's long side, capped, so a zoomed illustration stays sharp without an unbounded bitmap.
@Composable
private fun rememberDetailRequest(source: String): ImageRequest {
    val context = LocalContext.current
    val window = LocalWindowInfo.current.containerSize
    val side =
        (maxOf(a = window.width, b = window.height) * ZOOM_DETAIL)
            .coerceIn(minimumValue = 1, maximumValue = MAX_DECODED_SIDE)

    return remember(source, side) {
        ImageRequest
            .Builder(context)
            .data(source)
            .size(side)
            .build()
    }
}
