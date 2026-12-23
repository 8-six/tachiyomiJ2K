package eu.kanade.tachiyomi.feature.settings.screens

import android.content.res.Resources
import androidx.compose.ui.graphics.Color
import eu.kanade.tachiyomi.core.designsystem.theme.NovelPaper
import eu.kanade.tachiyomi.core.designsystem.theme.NovelPapers
import eu.kanade.tachiyomi.core.designsystem.theme.toHex
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoice
import eu.kanade.tachiyomi.feature.settings.components.SettingsReaderOptions
import eu.kanade.tachiyomi.feature.settings.state.NOVEL_FONT_NAMES
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelChoice
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelColor
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelState
import eu.kanade.tachiyomi.feature.settings.state.color

private const val OPAQUE = 0xFF shl 24
private const val TENTHS = 10f
private const val HUNDREDTHS = 100f

private val READING_MODES =
    indexed(R.string.novel_mode_continuous, R.string.novel_mode_chapter, R.string.novel_mode_paged)

// In the order of the novel reader's NovelReaderTheme, which stores its position.
private val THEMES =
    indexed(
        R.string.app_theme,
        R.string.novel_theme_light,
        R.string.novel_theme_sepia,
        R.string.novel_theme_dark,
        R.string.black,
        R.string.novel_theme_custom,
        R.string.e_ink,
    )

private val ALIGNMENTS = indexed(R.string.left, R.string.center, R.string.right, R.string.novel_justify)

// The reader sheet's slider ranges, so a value set there is always in the list.
private val TEXT_SIZES = 12..36
private val LINE_HEIGHTS = 10..25
private val LETTER_SPACINGS = -5..20
private val PARAGRAPH_SPACINGS = 0..20
private val INDENTS = 0..40
private val MARGINS = 0..64
private val AUTO_SCROLL_SPEEDS = 1..10

// In the order of NOVEL_FONT_NAMES.
private val BUNDLED_FONTS =
    listOf(
        R.string.novel_font_system,
        R.string.novel_font_serif,
        R.string.novel_font_monospace,
        R.string.novel_font_nunito,
    )

/** The values and labels a list row of the Novel tab offers, for the row and for the settings search. */
internal fun SettingsNovelChoice.options(resources: Resources): SettingsReaderOptions =
    when (this) {
        SettingsNovelChoice.READING_MODE -> {
            resources.labels(READING_MODES)
        }

        SettingsNovelChoice.THEME -> {
            resources.labels(THEMES)
        }

        SettingsNovelChoice.TEXT_SIZE -> {
            resources.scaled(values = TEXT_SIZES, formatRes = R.string.sp_value)
        }

        SettingsNovelChoice.LINE_HEIGHT -> {
            resources
                .scaled(values = LINE_HEIGHTS, formatRes = R.string.times_value, divisor = TENTHS)
        }

        SettingsNovelChoice.LETTER_SPACING -> {
            resources
                .scaled(LETTER_SPACINGS, formatRes = R.string.em_fine_value, divisor = HUNDREDTHS)
        }

        SettingsNovelChoice.ALIGNMENT -> {
            resources.labels(ALIGNMENTS)
        }

        SettingsNovelChoice.PARAGRAPH_SPACING -> {
            resources
                .scaled(PARAGRAPH_SPACINGS, formatRes = R.string.em_value, divisor = TENTHS)
        }

        SettingsNovelChoice.PARAGRAPH_INDENT -> {
            resources
                .scaled(values = INDENTS, formatRes = R.string.em_value, divisor = TENTHS)
        }

        SettingsNovelChoice.HORIZONTAL_MARGIN, SettingsNovelChoice.VERTICAL_MARGIN -> {
            resources
                .scaled(values = MARGINS, formatRes = R.string.dp_value)
        }

        SettingsNovelChoice.AUTO_SCROLL_SPEED -> {
            resources.numbers(AUTO_SCROLL_SPEEDS)
        }
    }

/** What `novel_font` stores for each option of [fontChoice]. */
internal val SettingsNovelState.fontValues: List<String>
    get() = NOVEL_FONT_NAMES + importedFonts.map { font -> font.preferenceValue }

/** The bundled fonts and the imported ones; an imported font that is gone reads as the system font. */
internal fun SettingsNovelState.fontChoice(resources: Resources): SettingsChoice =
    SettingsChoice(
        options = BUNDLED_FONTS.map(resources::getString) + importedFonts.map { imported -> imported.label },
        selectedIndex = fontValues.indexOf(font).coerceAtLeast(0),
        defaultIndex = 0,
    )

internal val SettingsNovelState.importedFontNames: String
    get() = importedFonts.joinToString { imported -> imported.label }

/** The page the novel reader draws for the stored custom colors. */
internal fun SettingsNovelState.customPaper(): NovelPaper =
    customPaper(background = color(SettingsNovelColor.BACKGROUND), text = color(SettingsNovelColor.TEXT))

internal fun customPaper(
    background: Int,
    text: Int,
): NovelPaper {
    val page = Color(background or OPAQUE)

    return NovelPaper(background = page, text = if (text == 0) NovelPapers.textFor(page) else Color(text))
}

internal fun SettingsNovelState.customTextLabel(resources: Resources): String =
    if (color(SettingsNovelColor.TEXT) == 0) {
        resources.getString(R.string.automatic)
    } else {
        customPaper().text.toHex()
    }
