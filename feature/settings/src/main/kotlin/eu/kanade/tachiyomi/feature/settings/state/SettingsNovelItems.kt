package eu.kanade.tachiyomi.feature.settings.state

import androidx.annotation.StringRes
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.SettingsSection

/**
 * The rows of Settings > Reader > Novel. They edit the `novel_*` keys that the novel reader sheet also writes, so a
 * change in either place shows in the other.
 */
object SettingsNovelItems {
    val readingMode = mode("novel_reading_mode", R.string.default_reading_mode)

    val pageAnimation =
        item(
            key = "novel_page_animation",
            titleRes = R.string.novel_page_animation,
            categoryRes = R.string.reader_mode_and_screen,
            summaryRes = R.string.novel_page_animation_summary,
        )

    val keepScreenOn = mode("novel_keep_screen_on", R.string.keep_screen_on)

    val theme = item(key = "novel_theme", titleRes = R.string.novel_theme, categoryRes = R.string.novel_theme)

    val font = text("novel_font", R.string.novel_font)

    val textSize = text("novel_text_size_sp", R.string.novel_text_size)

    val lineHeight = text("novel_line_height_tenths", R.string.novel_line_height)

    val letterSpacing = text("novel_letter_spacing", R.string.novel_letter_spacing)

    val alignment = text("novel_alignment", R.string.novel_alignment)

    val hyphenation = text("novel_hyphenation", R.string.novel_hyphenation)

    val bionicReading =
        item(
            key = "novel_bionic_reading",
            titleRes = R.string.novel_bionic_reading,
            categoryRes = R.string.novel_text,
            summaryRes = R.string.novel_bionic_reading_summary,
        )

    val paragraphSpacing = layout("novel_paragraph_spacing_tenths", R.string.novel_paragraph_spacing)

    val paragraphIndent = layout("novel_paragraph_indent_tenths", R.string.novel_paragraph_indent)

    val horizontalMargin = layout("novel_margin_horizontal", R.string.novel_side_margins)

    val verticalMargin = layout("novel_margin_vertical", R.string.novel_vertical_margins)

    val autoScrollSpeed =
        item(
            key = "novel_auto_scroll_speed",
            titleRes = R.string.novel_scroll_speed,
            categoryRes = R.string.auto_scroll,
        )

    val volumeKeys =
        item(key = "novel_volume_keys", titleRes = R.string.volume_keys, categoryRes = R.string.navigation)

    val invertVolumeKeys =
        item(
            key = "novel_volume_keys_inverted",
            titleRes = R.string.invert_volume_keys,
            categoryRes = R.string.navigation,
        )

    val all: List<SettingsItem> =
        listOf(
            readingMode,
            pageAnimation,
            keepScreenOn,
            theme,
            font,
            textSize,
            lineHeight,
            letterSpacing,
            alignment,
            hyphenation,
            bionicReading,
            paragraphSpacing,
            paragraphIndent,
            horizontalMargin,
            verticalMargin,
            autoScrollSpeed,
            volumeKeys,
            invertVolumeKeys,
        )

    /** The keys of this tab, so a search hit on one opens the page on the Novel tab. */
    val keys: Set<String> = all.mapTo(mutableSetOf()) { item -> item.key }

    private fun mode(
        key: String,
        @StringRes titleRes: Int,
    ) = item(key = key, titleRes = titleRes, categoryRes = R.string.reader_mode_and_screen)

    private fun text(
        key: String,
        @StringRes titleRes: Int,
    ) = item(key = key, titleRes = titleRes, categoryRes = R.string.novel_text)

    private fun layout(
        key: String,
        @StringRes titleRes: Int,
    ) = item(key = key, titleRes = titleRes, categoryRes = R.string.novel_layout)

    private fun item(
        key: String,
        @StringRes titleRes: Int,
        @StringRes categoryRes: Int,
        @StringRes summaryRes: Int? = null,
    ) = SettingsItem(
        key = key,
        section = SettingsSection.READER,
        titleRes = titleRes,
        summaryRes = summaryRes,
        categoryRes = categoryRes,
        tabRes = R.string.novel,
    )
}
