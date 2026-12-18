package eu.kanade.tachiyomi.feature.reader.manga.state

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ColorMatrix
import eu.kanade.tachiyomi.feature.reader.shared.lut.ReaderLut

/**
 * The page filters the reader draws: [colorMatrix] alone is a colour filter on each page image; sharpening or a LUT
 * needs the GPU shader, which then takes the matrix into the same pass.
 */
@Immutable
data class PageEffects(
    val colorMatrix: ColorMatrix? = null,
    /** 0 for none, up to 1 for J2K's strongest sharpening. */
    val sharpen: Float = 0f,
    val lut: ReaderLut? = null,
) {
    val isShaderNeeded: Boolean
        get() = sharpen > 0f || lut != null
}

/**
 * The filters for these settings. Sharpening and the LUT only apply where [isGpuSupported], as in J2K; elsewhere the
 * colour matrix still applies on its own.
 */
fun MangaReaderUiState.pageEffects(isGpuSupported: Boolean): PageEffects =
    PageEffects(
        colorMatrix = settings.pageColorMatrix(),
        sharpen = if (isGpuSupported) settings.sharpen.coerceIn(SHARPEN_RANGE) / SHARPEN_RANGE.last.toFloat() else 0f,
        lut = lut.takeIf { isGpuSupported && settings.isLutEnabled },
    )
