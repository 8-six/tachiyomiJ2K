package eu.kanade.tachiyomi.feature.reader.manga.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.core.graphics.get
import eu.kanade.tachiyomi.feature.reader.manga.state.ContentBounds
import eu.kanade.tachiyomi.feature.reader.manga.state.PageScale
import eu.kanade.tachiyomi.feature.reader.manga.state.PageSide
import eu.kanade.tachiyomi.feature.reader.manga.state.findContentBounds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * One page, or J2K's loading spinner until its image is decoded. A half or a cropped page draws a region of the
 * decoded bitmap, so neither keeps a second copy of the page in memory.
 */
@Composable
internal fun MangaPage(
    image: ImageBitmap?,
    contentDescription: String,
    drawing: PageDrawing,
    modifier: Modifier = Modifier,
) {
    if (image == null) {
        Box(
            modifier = modifier.semantics { this.contentDescription = contentDescription },
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
    } else {
        val bounds by rememberContentBounds(image = image, isEnabled = drawing.isBorderCropped)
        val painter =
            remember(image, bounds, drawing.side) { image.regionPainter(bounds = bounds, side = drawing.side) }

        Image(
            painter = painter,
            contentDescription = contentDescription,
            modifier = modifier,
            alignment = drawing.alignment,
            contentScale = drawing.contentScale,
            colorFilter = drawing.colorFilter,
        )
    }
}

@Composable
private fun rememberContentBounds(
    image: ImageBitmap,
    isEnabled: Boolean,
) = produceState<ContentBounds?>(initialValue = null, image, isEnabled) {
    value =
        if (isEnabled) {
            // A composable has no injected dispatcher; Default keeps the pixel scan off the main thread.
            @Suppress("InjectDispatcher")
            withContext(Dispatchers.Default) {
                val bitmap = image.asAndroidBitmap()

                // A hardware bitmap cannot be read pixel by pixel; it is drawn uncropped.
                if (bitmap.config == Bitmap.Config.HARDWARE) {
                    null
                } else {
                    findContentBounds(width = bitmap.width, height = bitmap.height) { x, y -> bitmap[x, y] }
                }
            }
        } else {
            null
        }
}

private fun ImageBitmap.regionPainter(
    bounds: ContentBounds?,
    side: PageSide?,
): BitmapPainter {
    val area = bounds ?: ContentBounds(left = 0, top = 0, right = width, bottom = height)
    val middle = area.left + area.width / 2
    val left = if (side == PageSide.RIGHT) middle else area.left
    val right = if (side == PageSide.LEFT) middle else area.right

    return BitmapPainter(
        image = this,
        srcOffset = IntOffset(x = left, y = area.top),
        srcSize = IntSize(width = right - left, height = area.height),
    )
}

internal fun PageScale.contentScale(): ContentScale =
    when (this) {
        PageScale.FIT_SCREEN, PageScale.SMART_FIT -> ContentScale.Fit
        PageScale.STRETCH -> ContentScale.FillBounds
        PageScale.FIT_WIDTH -> ContentScale.FillWidth
        PageScale.FIT_HEIGHT -> ContentScale.FillHeight
        PageScale.ORIGINAL -> ContentScale.None
    }
