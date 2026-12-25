package eu.kanade.tachiyomi.core.preferences

@Suppress("TooManyFunctions") // One accessor per J2K preference key in this category.
internal class DefaultNovelPreferences(
    private val store: PreferenceStore,
) : NovelPreferences {
    override fun novelPluginRepos(): Preference<Set<String>> = store.getStringSet("novel_plugin_repos", emptySet())

    override fun sourceContentType(): Preference<Int> = store.getInt("source_content_type", -1)

    override fun novelsTab(): Preference<Int> = store.getInt("novels_tab", 0)

    override fun recentsContentType(): Preference<Int> = store.getInt("recents_content_type", 0)

    override fun novelGroupLibraryBy(): Preference<Int> = store.getInt("novel_group_library_by", 0)

    override fun novelLastUsedCategory(): Preference<Int> = store.getInt("novel_last_used_category", 0)

    override fun novelLastUsedCategoryAtTop(): Preference<Boolean> =
        store.getBoolean(
            "novel_last_used_category_at_top",
            true,
        )

    override fun novelReadingMode(): Preference<Int> = store.getInt("novel_reading_mode", 0)

    override fun novelSeriesReadingMode(seriesKey: String): Preference<Int> =
        store.getInt(
            "novel_reading_mode_$seriesKey",
            -1,
        )

    override fun novelAlignment(): Preference<Int> =
        store.getInt(
            "novel_alignment",
            if (novelJustify().get()) PreferenceNumbers.NOVEL_ALIGNMENT_JUSTIFIED else 0,
        )

    override fun novelFont(): Preference<String> = store.getString(key = "novel_font", defaultValue = "default")

    override fun novelTextSize(): Preference<Int> =
        store.getInt(
            "novel_text_size_sp",
            PreferenceNumbers.NOVEL_TEXT_SIZE_SP,
        )

    override fun novelLineHeight(): Preference<Int> =
        store.getInt(
            "novel_line_height_tenths",
            PreferenceNumbers.NOVEL_LINE_HEIGHT_TENTHS,
        )

    override fun novelLetterSpacing(): Preference<Int> = store.getInt("novel_letter_spacing", 0)

    override fun novelParagraphSpacing(): Preference<Int> =
        store.getInt(
            "novel_paragraph_spacing_tenths",
            PreferenceNumbers.NOVEL_PARAGRAPH_SPACING_TENTHS,
        )

    override fun novelParagraphIndent(): Preference<Int> = store.getInt("novel_paragraph_indent_tenths", 0)

    override fun novelHorizontalMargin(): Preference<Int> =
        store.getInt(
            "novel_margin_horizontal",
            PreferenceNumbers.NOVEL_HORIZONTAL_MARGIN,
        )

    override fun novelVerticalMargin(): Preference<Int> =
        store.getInt(
            "novel_margin_vertical",
            PreferenceNumbers.NOVEL_VERTICAL_MARGIN,
        )

    override fun novelJustify(): Preference<Boolean> = store.getBoolean("novel_justify", false)

    override fun novelHyphenation(): Preference<Boolean> = store.getBoolean("novel_hyphenation", true)

    override fun novelTheme(): Preference<Int> = store.getInt("novel_theme", 0)

    override fun novelCustomBackground(): Preference<Int> =
        store.getInt(
            "novel_custom_background",
            PreferenceNumbers.NOVEL_CUSTOM_BACKGROUND,
        )

    override fun novelSavedThemes(): Preference<Set<String>> = store.getStringSet("novel_saved_themes", emptySet())

    override fun novelCustomText(): Preference<Int> = store.getInt("novel_custom_text", 0)

    override fun novelVolumeKeys(): Preference<Boolean> = store.getBoolean("novel_volume_keys", false)

    override fun novelVolumeKeysInverted(): Preference<Boolean> = store.getBoolean("novel_volume_keys_inverted", false)

    override fun novelKeepScreenOn(): Preference<Boolean> = store.getBoolean("novel_keep_screen_on", true)

    override fun novelCustomBrightness(): Preference<Boolean> = store.getBoolean("novel_custom_brightness", false)

    override fun novelCustomBrightnessValue(): Preference<Int> = store.getInt("novel_custom_brightness_value", 0)

    override fun novelPageAnimation(): Preference<Boolean> = store.getBoolean("novel_page_animation", true)

    override fun novelBionicReading(): Preference<Boolean> = store.getBoolean("novel_bionic_reading", false)

    override fun novelAutoScrollSpeed(): Preference<Int> =
        store.getInt(
            "novel_auto_scroll_speed",
            PreferenceNumbers.NOVEL_AUTO_SCROLL_SPEED,
        )
}
