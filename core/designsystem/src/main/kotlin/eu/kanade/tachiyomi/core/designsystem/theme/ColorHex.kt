package eu.kanade.tachiyomi.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

private const val HEX_DIGITS = 6
private const val HEX_RADIX = 16
private const val RGB_MASK = 0xFFFFFF
private const val OPAQUE = 0xFF000000.toInt()

/** "#RRGGBB", as J2K shows and stores a novel theme color; the alpha is left out. */
fun Color.toHex(): String =
    "#" + (toArgb() and RGB_MASK).toString(HEX_RADIX).uppercase().padStart(length = HEX_DIGITS, padChar = '0')

/** An opaque color from "#RRGGBB" or "RRGGBB", or null. */
fun parseHexColor(text: String): Color? {
    val digits = text.trim().removePrefix("#")
    // toIntOrNull accepts a sign, which is no hex digit.
    val isHex = digits.length == HEX_DIGITS && digits.all { char -> char.isLetterOrDigit() }

    return digits
        .takeIf { isHex }
        ?.toIntOrNull(HEX_RADIX)
        ?.let { rgb -> Color(rgb or OPAQUE) }
}
