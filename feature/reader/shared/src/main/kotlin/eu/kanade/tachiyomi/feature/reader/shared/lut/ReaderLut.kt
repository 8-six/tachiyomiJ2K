package eu.kanade.tachiyomi.feature.reader.shared.lut

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap

/** A parsed LUT as the page shader samples it: [CubeLut.toStripPixels] in a bitmap made once, off the main thread. */
@Immutable
data class ReaderLut(
    val size: Int,
    val texture: ImageBitmap,
)
