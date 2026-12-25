package eu.kanade.tachiyomi.feature.reader.shared

import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import kotlin.math.abs

private const val PERCENT = 100f
private const val MIN_WINDOW_BRIGHTNESS = 0.01f
private const val DIM_STEP = 2.56
private const val CHANNEL_MAX = 255f

/** J2K's custom brightness; with a [value] below 0 the screen stays at its minimum under a black overlay. */
@Immutable
data class ReaderBrightness(
    val isCustom: Boolean = false,
    val value: Int = 0,
) {
    /** The window's screen brightness in 0..1, or null to keep the system brightness. */
    val window: Float?
        get() =
            when {
                !isCustom || value == 0 -> null
                value > 0 -> value / PERCENT
                else -> MIN_WINDOW_BRIGHTNESS
            }

    /** The black overlay's alpha in 0..1 for a negative brightness, as J2K computes it. */
    val dimAlpha: Float
        get() = if (isCustom && value < 0) (abs(value) * DIM_STEP).toInt() / CHANNEL_MAX else 0f

    companion object {
        val VALUES = -75..100
    }
}

/** Draws the black overlay of a negative [brightness] over this content. */
fun Modifier.readerDim(brightness: ReaderBrightness): Modifier =
    if (brightness.dimAlpha == 0f) {
        this
    } else {
        drawWithContent {
            drawContent()
            drawRect(color = Color.Black.copy(alpha = brightness.dimAlpha))
        }
    }
