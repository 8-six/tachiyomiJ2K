package eu.kanade.tachiyomi.feature.reader.novel.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.preferences.Preference
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.feature.reader.shared.ReaderBrightness
import eu.kanade.tachiyomi.feature.reader.shared.ReaderOrientation

/**
 * The novel reader preferences of one session, with J2K's keys and defaults. Sizes keep the stored units: [textSize]
 * in sp, [lineHeightTenths] and [indentTenths] in tenths (of a line and of an em), [letterSpacing] in hundredths of an
 * em, margins in dp, and the custom colors as ARGB, where a [customText] of 0 means a color picked from the background.
 * [paragraphSpacingTenths] is the gap between paragraphs in tenths of the text size. [importedFont] names a file the
 * user imported and wins over [font]. The orientation follows the work's `viewer_flags` like the manga reader, and
 * [isFullscreen], [isPageNumberShown] and [isTransitionAlwaysShown] are the preferences both readers share.
 */
@Immutable
data class NovelReaderSettings(
    val defaultReadingMode: NovelReadingMode = NovelReadingMode.CONTINUOUS,
    val seriesReadingMode: NovelReadingMode? = null,
    val theme: NovelReaderTheme = NovelReaderTheme.APP,
    val customBackground: Int = DEFAULT_CUSTOM_BACKGROUND,
    val customText: Int = 0,
    val font: NovelFont = NovelFont.SYSTEM,
    val textSize: Int = DEFAULT_TEXT_SIZE,
    val lineHeightTenths: Int = DEFAULT_LINE_HEIGHT_TENTHS,
    val letterSpacing: Int = 0,
    val indentTenths: Int = 0,
    val horizontalMargin: Int = DEFAULT_HORIZONTAL_MARGIN,
    val verticalMargin: Int = DEFAULT_VERTICAL_MARGIN,
    val alignment: NovelTextAlign = NovelTextAlign.LEFT,
    val isPageAnimated: Boolean = true,
    val isKeepScreenOn: Boolean = true,
    val isHyphenated: Boolean = true,
    val isBionic: Boolean = false,
    val autoScrollSpeed: Int = DEFAULT_AUTO_SCROLL_SPEED,
    val isVolumeKeys: Boolean = false,
    val isVolumeKeysInverted: Boolean = false,
    val paragraphSpacingTenths: Int = DEFAULT_PARAGRAPH_SPACING_TENTHS,
    val defaultOrientation: ReaderOrientation = ReaderOrientation.FREE,
    val seriesOrientation: ReaderOrientation? = null,
    val isFullscreen: Boolean = true,
    val importedFont: String? = null,
    val savedThemes: List<NovelSavedTheme> = emptyList(),
    val isPageNumberShown: Boolean = true,
    val isTransitionAlwaysShown: Boolean = true,
    val brightness: ReaderBrightness = ReaderBrightness(),
) {
    /** J2K turns page motion off for the e-ink theme, whatever the animation setting. */
    val isPageMotionOn: Boolean
        get() = isPageAnimated && theme != NovelReaderTheme.E_INK

    val readingMode: NovelReadingMode
        get() = seriesReadingMode ?: defaultReadingMode

    val orientation: ReaderOrientation
        get() = seriesOrientation ?: defaultOrientation

    companion object {
        const val DEFAULT_CUSTOM_BACKGROUND = -725_800
        const val DEFAULT_TEXT_SIZE = 18
        const val DEFAULT_LINE_HEIGHT_TENTHS = 15
        const val DEFAULT_HORIZONTAL_MARGIN = 20
        const val DEFAULT_VERTICAL_MARGIN = 16
        const val DEFAULT_AUTO_SCROLL_SPEED = 4
        const val DEFAULT_PARAGRAPH_SPACING_TENTHS = 8

        /** J2K stores an imported font in `novel_font` as this prefix and the file name. */
        const val IMPORTED_FONT_PREFIX = "file:"

        val TextSizes = 12..36
        val LineHeights = 10..25
        val LetterSpacings = -5..20
        val Indents = 0..40
        val Margins = 0..64
        val AutoScrollSpeeds = 1..10
        val ParagraphSpacings = 0..20

        /** Reads SharedPreferences, so call it off the main thread. */
        fun read(
            preferences: Preferences,
            seriesKey: String,
        ): NovelReaderSettings {
            val font = preferences.novelFont().get()

            return NovelReaderSettings(
                defaultReadingMode =
                    NovelReadingMode.fromPreference(preferences.novelReadingMode().get())
                        ?: NovelReadingMode.CONTINUOUS,
                seriesReadingMode =
                    NovelReadingMode
                        .fromPreference(preferences.novelSeriesReadingMode(seriesKey).get()),
                theme = NovelReaderTheme.fromPreference(preferences.novelTheme().get()),
                customBackground = preferences.novelCustomBackground().get(),
                customText = preferences.novelCustomText().get(),
                font = NovelFont.fromPreference(font),
                importedFont = font.removePrefix(IMPORTED_FONT_PREFIX).takeIf { font.startsWith(IMPORTED_FONT_PREFIX) },
                textSize = preferences.novelTextSize().get().coerceIn(TextSizes),
                lineHeightTenths = preferences.novelLineHeight().get().coerceIn(LineHeights),
                letterSpacing = preferences.novelLetterSpacing().get().coerceIn(LetterSpacings),
                indentTenths = preferences.novelParagraphIndent().get().coerceIn(Indents),
                horizontalMargin = preferences.novelHorizontalMargin().get().coerceIn(Margins),
                verticalMargin = preferences.novelVerticalMargin().get().coerceIn(Margins),
                alignment = NovelTextAlign.fromPreference(preferences.novelAlignment().get()),
                isPageAnimated = preferences.novelPageAnimation().get(),
                isKeepScreenOn = preferences.novelKeepScreenOn().get(),
                isHyphenated = preferences.novelHyphenation().get(),
                isBionic = preferences.novelBionicReading().get(),
                autoScrollSpeed = preferences.novelAutoScrollSpeed().get().coerceIn(AutoScrollSpeeds),
                isVolumeKeys = preferences.novelVolumeKeys().get(),
                isVolumeKeysInverted = preferences.novelVolumeKeysInverted().get(),
                paragraphSpacingTenths = preferences.novelParagraphSpacing().get().coerceIn(ParagraphSpacings),
                defaultOrientation =
                    ReaderOrientation.fromFlag(preferences.defaultOrientationType().get()) ?: ReaderOrientation.FREE,
                isFullscreen = preferences.fullscreen().get(),
                savedThemes = NovelSavedTheme.fromPreferences(preferences.novelSavedThemes().get()),
                isPageNumberShown = preferences.showPageNumber().get(),
                isTransitionAlwaysShown = preferences.alwaysShowChapterTransition().get(),
                brightness =
                    ReaderBrightness(
                        isCustom = preferences.novelCustomBrightness().get(),
                        value = preferences.novelCustomBrightnessValue().get().coerceIn(ReaderBrightness.VALUES),
                    ),
            )
        }
    }
}

/** Writes the values that differ from the stored ones, so untouched keys keep following their defaults. */
fun NovelReaderSettings.write(
    preferences: Preferences,
    seriesKey: String,
) {
    val series = preferences.novelSeriesReadingMode(seriesKey)
    val mode = seriesReadingMode

    if (mode == null) series.delete() else series.update(mode.preferenceValue)

    preferences.novelTheme().update(theme.preferenceValue)
    preferences.novelCustomBackground().update(customBackground)
    preferences.novelCustomText().update(customText)
    preferences
        .novelFont()
        .update(importedFont?.let { name -> NovelReaderSettings.IMPORTED_FONT_PREFIX + name } ?: font.preferenceValue)
    preferences.novelTextSize().update(textSize)
    preferences.novelLineHeight().update(lineHeightTenths)
    preferences.novelLetterSpacing().update(letterSpacing)
    preferences.novelParagraphIndent().update(indentTenths)
    preferences.novelHorizontalMargin().update(horizontalMargin)
    preferences.novelVerticalMargin().update(verticalMargin)
    preferences.novelAlignment().update(alignment.preferenceValue)
    // J2K before novel_alignment kept only this flag; it stays in step for backups read by older builds.
    preferences.novelJustify().update(alignment == NovelTextAlign.JUSTIFY)
    preferences.novelPageAnimation().update(isPageAnimated)
    preferences.novelHyphenation().update(isHyphenated)
    preferences.novelBionicReading().update(isBionic)
    preferences.novelAutoScrollSpeed().update(autoScrollSpeed)
    preferences.novelParagraphSpacing().update(paragraphSpacingTenths)
    preferences.fullscreen().update(isFullscreen)
    preferences.novelKeepScreenOn().update(isKeepScreenOn)
    preferences.showPageNumber().update(isPageNumberShown)
    preferences.alwaysShowChapterTransition().update(isTransitionAlwaysShown)
    preferences.novelCustomBrightness().update(brightness.isCustom)
    preferences.novelCustomBrightnessValue().update(brightness.value)
    preferences.novelSavedThemes().update(savedThemes.mapTo(LinkedHashSet()) { theme -> theme.preferenceValue })
}

private fun <T> Preference<T>.update(value: T) {
    if (get() != value) set(value)
}
