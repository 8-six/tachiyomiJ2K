package eu.kanade.tachiyomi.core.preferences

@Suppress("TooManyFunctions") // One accessor per J2K preference key in this category.
internal class DefaultReaderPreferences(
    private val store: PreferenceStore,
    private val defaults: PreferenceDefaults,
) : ReaderPreferences {
    override fun nightMode(): Preference<Int> = store.getInt(PreferenceKeys.NIGHT_MODE, -1)

    override fun themeDarkAmoled(): Preference<Boolean> = store.getBoolean(PreferenceKeys.THEME_DARK_AMOLED, false)

    override fun lightTheme(): Preference<String> =
        store.getString(
            key = PreferenceKeys.LIGHT_THEME,
            defaultValue = defaults.defaultTheme,
        )

    override fun darkTheme(): Preference<String> =
        store.getString(
            key = PreferenceKeys.DARK_THEME,
            defaultValue = defaults.defaultTheme,
        )

    override fun pageTransitions(): Preference<Boolean> = store.getBoolean(PreferenceKeys.ENABLE_TRANSITIONS, true)

    override fun pagerCutoutBehavior(): Preference<Int> = store.getInt(PreferenceKeys.PAGER_CUTOUT_BEHAVIOR, 0)

    override fun landscapeCutoutBehavior(): Preference<Int> = store.getInt("landscape_cutout_behavior", 0)

    override fun doubleTapAnimSpeed(): Preference<Int> =
        store.getInt(
            PreferenceKeys.DOUBLE_TAP_ANIMATION_SPEED,
            PreferenceNumbers.DOUBLE_TAP_ANIM_SPEED_MS,
        )

    override fun showPageNumber(): Preference<Boolean> = store.getBoolean(PreferenceKeys.SHOW_PAGE_NUMBER, true)

    override fun fullscreen(): Preference<Boolean> = store.getBoolean(PreferenceKeys.FULLSCREEN, true)

    override fun keepScreenOn(): Preference<Boolean> = store.getBoolean(PreferenceKeys.KEEP_SCREEN_ON, true)

    override fun readerHdr(): Preference<Boolean> = store.getBoolean(PreferenceKeys.READER_HDR, false)

    override fun autoScrollSpeed(): Preference<Int> =
        store.getInt(
            PreferenceKeys.AUTO_SCROLL_SPEED,
            PreferenceNumbers.AUTO_SCROLL_SPEED,
        )

    override fun autoFlipInterval(): Preference<Int> =
        store.getInt(
            PreferenceKeys.AUTO_FLIP_INTERVAL,
            PreferenceNumbers.AUTO_FLIP_INTERVAL_SECONDS,
        )

    override fun automationDuration(): Preference<Int> = store.getInt(PreferenceKeys.AUTOMATION_DURATION, 0)

    override fun flashOnPageChange(): Preference<Boolean> = store.getBoolean(PreferenceKeys.FLASH_ON_PAGE_CHANGE, false)

    override fun flashDurationMillis(): Preference<Int> =
        store.getInt(
            PreferenceKeys.FLASH_DURATION_MILLIS,
            PreferenceNumbers.FLASH_DURATION_MILLIS,
        )

    override fun flashPageInterval(): Preference<Int> = store.getInt(PreferenceKeys.FLASH_PAGE_INTERVAL, 1)

    override fun flashColor(): Preference<FlashColor> = store.getEnum(PreferenceKeys.FLASH_COLOR, FlashColor.BLACK)

    override fun customBrightness(): Preference<Boolean> = store.getBoolean(PreferenceKeys.CUSTOM_BRIGHTNESS, false)

    override fun customBrightnessValue(): Preference<Int> = store.getInt(PreferenceKeys.CUSTOM_BRIGHTNESS_VALUE, 0)

    override fun colorFilter(): Preference<Boolean> = store.getBoolean(PreferenceKeys.COLOR_FILTER, false)

    override fun colorFilterValue(): Preference<Int> = store.getInt(PreferenceKeys.COLOR_FILTER_VALUE, 0)

    override fun colorFilterMode(): Preference<Int> = store.getInt(PreferenceKeys.COLOR_FILTER_MODE, 0)

    override fun defaultReadingMode(): Preference<Int> = store.getInt(PreferenceKeys.DEFAULT_READING_MODE, 2)

    override fun defaultOrientationType(): Preference<Int> =
        store.getInt(
            PreferenceKeys.DEFAULT_ORIENTATION_TYPE,
            PreferenceNumbers.DEFAULT_ORIENTATION_FLAG,
        )

    override fun imageScaleType(): Preference<Int> = store.getInt(PreferenceKeys.IMAGE_SCALE_TYPE, 1)

    override fun zoomStart(): Preference<Int> = store.getInt(PreferenceKeys.ZOOM_START, 1)

    override fun readerTheme(): Preference<Int> = store.getInt(PreferenceKeys.READER_THEME, 2)

    override fun cropBorders(): Preference<Boolean> = store.getBoolean(PreferenceKeys.CROP_BORDERS, false)

    override fun cropBordersWebtoon(): Preference<Boolean> =
        store.getBoolean(
            PreferenceKeys.CROP_BORDERS_WEBTOON,
            false,
        )

    override fun navigateToPan(): Preference<Boolean> = store.getBoolean("navigate_pan", true)

    override fun landscapeZoom(): Preference<Boolean> = store.getBoolean("landscape_zoom", false)

    override fun grayscale(): Preference<Boolean> = store.getBoolean("pref_grayscale", false)

    override fun invertedColors(): Preference<Boolean> = store.getBoolean("pref_inverted_colors", false)

    override fun readerColorPreset(): Preference<Int> = store.getInt("pref_reader_color_preset", 0)

    override fun readerContrast(): Preference<Int> = store.getInt("pref_reader_contrast", 0)

    override fun readerSharpen(): Preference<Int> = store.getInt("pref_reader_sharpen", 0)

    override fun readerLutEnabled(): Preference<Boolean> = store.getBoolean("pref_reader_lut_enabled", false)

    override fun readerLutName(): Preference<String> = store.getString(key = "pref_reader_lut_name", defaultValue = "")

    override fun webtoonSidePadding(): Preference<Int> = store.getInt(PreferenceKeys.WEBTOON_SIDE_PADDING, 0)

    override fun webtoonEnableZoomOut(): Preference<Boolean> =
        store.getBoolean(
            PreferenceKeys.WEBTOON_ENABLE_ZOOM_OUT,
            false,
        )

    override fun webtoonDisableZoom(): Preference<Boolean> =
        store.getBoolean(
            PreferenceKeys.WEBTOON_DISABLE_ZOOM,
            false,
        )

    override fun webtoonPageGap(): Preference<Int> = store.getInt(PreferenceKeys.WEBTOON_PAGE_GAP, 0)

    override fun readWithLongTap(): Preference<Boolean> = store.getBoolean(PreferenceKeys.READ_WITH_LONG_TAP, true)

    override fun readWithVolumeKeys(): Preference<Boolean> =
        store.getBoolean(
            PreferenceKeys.READ_WITH_VOLUME_KEYS,
            false,
        )

    override fun readWithVolumeKeysInverted(): Preference<Boolean> =
        store.getBoolean(
            PreferenceKeys.READ_WITH_VOLUME_KEYS_INVERTED,
            false,
        )

    override fun navigationModePager(): Preference<Int> = store.getInt(PreferenceKeys.NAVIGATION_MODE_PAGER, 0)

    override fun navigationModeWebtoon(): Preference<Int> = store.getInt(PreferenceKeys.NAVIGATION_MODE_WEBTOON, 0)

    override fun pagerNavInverted(): Preference<TappingInvertMode> =
        store.getEnum(
            PreferenceKeys.PAGER_NAV_INVERTED,
            TappingInvertMode.NONE,
        )

    override fun webtoonNavInverted(): Preference<TappingInvertMode> =
        store.getEnum(
            PreferenceKeys.WEBTOON_NAV_INVERTED,
            TappingInvertMode.NONE,
        )

    override fun pageLayout(): Preference<Int> = store.getInt(PreferenceKeys.PAGE_LAYOUT, 2)

    override fun automaticSplitsPage(): Preference<Boolean> =
        store.getBoolean(
            PreferenceKeys.AUTOMATIC_SPLITS_PAGE,
            false,
        )

    override fun invertDoublePages(): Preference<Boolean> = store.getBoolean(PreferenceKeys.INVERT_DOUBLE_PAGES, false)

    override fun webtoonPageLayout(): Preference<Int> = store.getInt(PreferenceKeys.WEBTOON_PAGE_LAYOUT, 0)

    override fun webtoonReaderHideThreshold(): Preference<PreferenceValues.ReaderHideThreshold> =
        store.getEnum(
            "reader_hide_threshold",
            PreferenceValues.ReaderHideThreshold.LOW,
        )

    override fun webtoonInvertDoublePages(): Preference<Boolean> =
        store.getBoolean(
            PreferenceKeys.WEBTOON_INVERT_DOUBLE_PAGES,
            false,
        )

    override fun readerBottomButtons(): Preference<Set<String>> =
        store.getStringSet(
            PreferenceKeys.READER_BOTTOM_BUTTONS,
            setOf("vc", "wb", "pl", "cbw"),
        )

    override fun readerVerticalSeekbarModes(): Preference<Set<String>> =
        store.getStringSet(
            PreferenceKeys.READER_VERTICAL_SEEKBAR_MODES,
            setOf("4", "5"),
        )

    override fun readerVerticalSeekbarDockLeft(): Preference<Boolean> =
        store.getBoolean(
            PreferenceKeys.READER_VERTICAL_SEEKBAR_DOCK_LEFT,
            false,
        )

    override fun readerVerticalSeekbarHeightPercent(): Preference<Int> =
        store.getInt(
            PreferenceKeys.READER_VERTICAL_SEEKBAR_HEIGHT_PERCENT,
            PreferenceNumbers.READER_VERTICAL_SEEKBAR_HEIGHT_PERCENT,
        )

    override fun showNavigationOverlayNewUser(): Preference<Boolean> =
        store.getBoolean(
            PreferenceKeys.SHOW_NAVIGATION_OVERLAY_NEW_USER,
            true,
        )

    override fun showNavigationOverlayNewUserWebtoon(): Preference<Boolean> =
        store.getBoolean(
            PreferenceKeys.SHOW_NAVIGATION_OVERLAY_NEW_USER_WEBTOON,
            true,
        )

    override fun preloadSize(): Preference<Int> =
        store.getInt(
            PreferenceKeys.PRELOAD_SIZE,
            PreferenceNumbers.PRELOAD_SIZE,
        )
}
