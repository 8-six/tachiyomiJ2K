package eu.kanade.tachiyomi.feature.reader.novel.state

import androidx.compose.runtime.Immutable

/**
 * A custom color pair kept in J2K's `novel_saved_themes` as "#RRGGBB:text", where text is the ARGB text color and 0
 * means a color picked from the background, as in [NovelReaderSettings.customText].
 */
@Immutable
data class NovelSavedTheme(
    val background: Int,
    val text: Int,
) {
    val preferenceValue: String
        get() = "${hex(background)}$SEPARATOR$text"

    companion object {
        /** J2K's sheet offers Save only below this count. */
        const val MAX_SAVED = 24

        private const val SEPARATOR = ':'
        private const val RGB_MASK = 0xFFFFFF
        private const val OPAQUE = 0xFF000000.toInt()
        private const val HEX_DIGITS = 6
        private const val HEX_RADIX = 16

        /** An entry J2K wrote, or null when it is malformed. */
        fun fromPreference(value: String): NovelSavedTheme? {
            val parts = value.split(SEPARATOR, limit = 2)
            val background = parseHex(parts.first())
            val text = parts.getOrNull(1)?.run { trim().toIntOrNull() }

            return if (background != null &&
                text != null
            ) {
                NovelSavedTheme(background = background, text = text)
            } else {
                null
            }
        }

        /** The stored set in J2K's order: sorted by the stored text, malformed entries dropped, duplicates merged. */
        fun fromPreferences(values: Set<String>): List<NovelSavedTheme> =
            values
                .asSequence()
                .sorted()
                .mapNotNull(::fromPreference)
                .distinctBy { theme -> theme.preferenceValue }
                .toList()

        fun hex(color: Int): String =
            "#" + (color and RGB_MASK).toString(HEX_RADIX).uppercase().padStart(HEX_DIGITS, '0')

        private fun parseHex(text: String): Int? {
            val value = text.trim().removePrefix("#")

            return value
                .takeIf { it.length == HEX_DIGITS }
                ?.toIntOrNull(HEX_RADIX)
                ?.let { rgb -> rgb or OPAQUE }
        }
    }
}

/** The custom colors as a saved theme, with the background made opaque as J2K stores it. */
val NovelReaderSettings.customTheme: NovelSavedTheme
    get() = NovelSavedTheme(background = customBackground or (0xFF shl 24), text = customText)

/** Whether the sheet offers to save the custom colors: only for the custom theme, once, and below J2K's cap. */
val NovelReaderSettings.isThemeSavable: Boolean
    get() =
        theme == NovelReaderTheme.CUSTOM &&
            savedThemes.size < NovelSavedTheme.MAX_SAVED &&
            savedThemes.none { saved -> saved.preferenceValue == customTheme.preferenceValue }

/** Whether [saved] is the theme the reader shows now. */
fun NovelReaderSettings.isShowing(saved: NovelSavedTheme): Boolean =
    theme == NovelReaderTheme.CUSTOM && customTheme.preferenceValue == saved.preferenceValue

/** Adds the custom colors to the saved themes, in J2K's stored order, when [isThemeSavable] allows it. */
fun NovelReaderSettings.withThemeSaved(): NovelReaderSettings =
    if (isThemeSavable) {
        copy(savedThemes = (savedThemes + customTheme).sortedBy { saved -> saved.preferenceValue })
    } else {
        this
    }

/** Shows [saved] as the custom theme, as J2K's Apply does. */
fun NovelReaderSettings.withSavedThemeApplied(saved: NovelSavedTheme): NovelReaderSettings =
    copy(theme = NovelReaderTheme.CUSTOM, customBackground = saved.background, customText = saved.text)

fun NovelReaderSettings.withoutSavedTheme(saved: NovelSavedTheme): NovelReaderSettings =
    copy(savedThemes = savedThemes.filterNot { theme -> theme.preferenceValue == saved.preferenceValue })
