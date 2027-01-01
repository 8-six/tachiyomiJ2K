package eu.kanade.tachiyomi.feature.reader.manga.components

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.core.graphics.get
import eu.kanade.tachiyomi.feature.reader.manga.state.ContentBounds
import eu.kanade.tachiyomi.feature.reader.manga.state.PageSide
import eu.kanade.tachiyomi.feature.reader.manga.state.findContentBounds
import eu.kanade.tachiyomi.feature.reader.manga.state.pageRegion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A decoded page and, when its borders are cropped, the part inside them. */
internal data class PageArt(
    val image: ImageBitmap,
    val bounds: ContentBounds? = null,
)

/** The part that is drawn when the page shows only its [side], or all of it. */
internal fun PageArt.region(side: PageSide?): ContentBounds =
    pageRegion(width = image.width, height = image.height, bounds = bounds, side = side)

/**
 * The page to draw, or null until it is decoded and, with [isBorderCropped], its borders are found, so it does not
 * show uncropped first and then change its size. Turning the crop on keeps the page in view while it is measured.
 */
@Composable
internal fun rememberPageArt(
    image: ImageBitmap?,
    isBorderCropped: Boolean,
): PageArt? {
    var art by remember(image) {
        mutableStateOf(if (image == null || isBorderCropped) null else PageArt(image))
    }

    LaunchedEffect(image, isBorderCropped) {
        if (image != null) art = PageArt(image = image, bounds = if (isBorderCropped) image.contentBounds() else null)
    }

    return art
}

private suspend fun ImageBitmap.contentBounds(): ContentBounds? {
    val bitmap = asAndroidBitmap()

    // A hardware bitmap cannot be read pixel by pixel; it is drawn uncropped.
    if (bitmap.config == Bitmap.Config.HARDWARE) return null

    // A composable has no injected dispatcher; Default keeps the pixel scan off the main thread.
    @Suppress("InjectDispatcher")
    return withContext(Dispatchers.Default) {
        findContentBounds(width = bitmap.width, height = bitmap.height) { x, y -> bitmap[x, y] }
    }
}
