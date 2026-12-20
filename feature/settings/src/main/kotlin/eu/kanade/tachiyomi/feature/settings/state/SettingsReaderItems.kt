package eu.kanade.tachiyomi.feature.settings.state

import androidx.annotation.StringRes
import eu.kanade.tachiyomi.core.preferences.PreferenceKeys
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.SettingsSection

/** The rows of Settings > Reader, in J2K's page order. The reader sheet edits the same keys for one entry. */
object SettingsReaderItems {
    val readingMode = general(PreferenceKeys.DEFAULT_READING_MODE, R.string.default_reading_mode)

    val doubleTapSpeed = general(PreferenceKeys.DOUBLE_TAP_ANIMATION_SPEED, R.string.double_tap_anim_speed)

    val pageTransitions = general(PreferenceKeys.ENABLE_TRANSITIONS, R.string.animate_page_transitions)

    val bottomButtons = general(PreferenceKeys.READER_BOTTOM_BUTTONS, R.string.display_buttons_bottom_reader)

    val orientation = display(PreferenceKeys.DEFAULT_ORIENTATION_TYPE, R.string.default_orientation)

    val background = display(PreferenceKeys.READER_THEME, R.string.background_color)

    val fullscreen = display(PreferenceKeys.FULLSCREEN, R.string.fullscreen)

    val keepScreenOn = display(PreferenceKeys.KEEP_SCREEN_ON, R.string.keep_screen_on)

    val hdr =
        item(
            key = PreferenceKeys.READER_HDR,
            titleRes = R.string.reader_hdr_pages,
            categoryRes = R.string.display,
            summaryRes = R.string.reader_hdr_pages_summary,
        )

    /** J2K's row key; the row picks a file and stores no value of its own. */
    val lut = display("reader_lut_file", R.string.reader_color_lut_file)

    val showPageNumber = display(PreferenceKeys.SHOW_PAGE_NUMBER, R.string.show_page_number)

    val landscapeCutout = display("landscape_cutout_behavior", R.string.cutout_area_behavior_landscape)

    val flash =
        item(
            key = PreferenceKeys.FLASH_ON_PAGE_CHANGE,
            titleRes = R.string.flash_page_on_change,
            categoryRes = R.string.e_ink,
            summaryRes = R.string.flash_page_on_change_summary,
        )

    val flashDuration =
        item(
            key = PreferenceKeys.FLASH_DURATION_MILLIS,
            titleRes = R.string.flash_duration,
            categoryRes = R.string.e_ink,
        )

    val flashInterval =
        item(
            key = PreferenceKeys.FLASH_PAGE_INTERVAL,
            titleRes = R.string.flash_page_interval,
            categoryRes = R.string.e_ink,
        )

    val flashColor =
        item(key = PreferenceKeys.FLASH_COLOR, titleRes = R.string.flash_with, categoryRes = R.string.e_ink)

    val autoScrollSpeed =
        item(
            key = PreferenceKeys.AUTO_SCROLL_SPEED,
            titleRes = R.string.auto_scroll_speed,
            categoryRes = R.string.auto_scroll,
        )

    val autoFlipInterval =
        item(
            key = PreferenceKeys.AUTO_FLIP_INTERVAL,
            titleRes = R.string.auto_flip_interval,
            categoryRes = R.string.auto_scroll,
        )

    val automationDuration =
        item(
            key = PreferenceKeys.AUTOMATION_DURATION,
            titleRes = R.string.auto_scroll_stop_after,
            categoryRes = R.string.auto_scroll,
        )

    val skipRead = reading(PreferenceKeys.SKIP_READ, R.string.skip_read_chapters)

    val skipFiltered = reading(PreferenceKeys.SKIP_FILTERED, R.string.skip_filtered_chapters)

    val skipDupe = reading("skip_dupe", R.string.skip_dupe_chapters)

    val chapterTransition =
        item(
            key = PreferenceKeys.ALWAYS_SHOW_CHAPTER_TRANSITION,
            titleRes = R.string.always_show_chapter_transition,
            categoryRes = R.string.reading,
            summaryRes = R.string.if_disabled_transition_will_skip,
        )

    val pagerTapZones = paged(PreferenceKeys.NAVIGATION_MODE_PAGER, R.string.tap_zones)

    val pagerInvertTaps = paged(PreferenceKeys.PAGER_NAV_INVERTED, R.string.invert_tapping)

    val scaleType = paged(PreferenceKeys.IMAGE_SCALE_TYPE, R.string.scale_type)

    val pagerCutout =
        item(
            key = PreferenceKeys.PAGER_CUTOUT_BEHAVIOR,
            titleRes = R.string.cutout_area_behavior,
            categoryRes = R.string.paged,
            summaryRes = R.string.cutout_behavior_only_applies,
        )

    val landscapeZoom = paged("landscape_zoom", R.string.zoom_double_page_spreads)

    val zoomStart = paged(PreferenceKeys.ZOOM_START, R.string.zoom_start_position)

    val pagerCropBorders = paged(PreferenceKeys.CROP_BORDERS, R.string.crop_borders)

    val navigateToPan = paged("navigate_pan", R.string.navigate_pan)

    val pageLayout = paged(PreferenceKeys.PAGE_LAYOUT, R.string.page_layout)

    val automaticSplits = paged(PreferenceKeys.AUTOMATIC_SPLITS_PAGE, R.string.split_double_pages_portrait)

    val invertDoublePages = paged(PreferenceKeys.INVERT_DOUBLE_PAGES, R.string.invert_double_pages)

    val webtoonTapZones = longStrip(PreferenceKeys.NAVIGATION_MODE_WEBTOON, R.string.tap_zones)

    val webtoonInvertTaps = longStrip(PreferenceKeys.WEBTOON_NAV_INVERTED, R.string.invert_tapping)

    val hideThreshold = longStrip("reader_hide_threshold", R.string.pref_hide_threshold)

    val webtoonCropBorders = longStrip(PreferenceKeys.CROP_BORDERS_WEBTOON, R.string.crop_borders)

    val sidePadding = longStrip(PreferenceKeys.WEBTOON_SIDE_PADDING, R.string.pref_webtoon_side_padding)

    val webtoonPageLayout = longStrip(PreferenceKeys.WEBTOON_PAGE_LAYOUT, R.string.page_layout)

    val webtoonInvertDoublePages = longStrip(PreferenceKeys.WEBTOON_INVERT_DOUBLE_PAGES, R.string.invert_double_pages)

    val zoomOut = longStrip(PreferenceKeys.WEBTOON_ENABLE_ZOOM_OUT, R.string.enable_zoom_out)

    val pageGap = longStrip(PreferenceKeys.WEBTOON_PAGE_GAP, R.string.webtoon_page_gap)

    val disableZoom = longStrip(PreferenceKeys.WEBTOON_DISABLE_ZOOM, R.string.disable_pinch_zoom)

    val volumeKeys =
        item(
            key = PreferenceKeys.READ_WITH_VOLUME_KEYS,
            titleRes = R.string.volume_keys,
            categoryRes = R.string.navigation,
        )

    val invertVolumeKeys =
        item(
            key = PreferenceKeys.READ_WITH_VOLUME_KEYS_INVERTED,
            titleRes = R.string.invert_volume_keys,
            categoryRes = R.string.navigation,
        )

    val verticalSeekbar =
        item(
            key = PreferenceKeys.READER_VERTICAL_SEEKBAR_MODES,
            titleRes = R.string.vertical_seekbar,
            categoryRes = R.string.navigation,
        )

    val verticalSeekbarHeight =
        item(
            key = PreferenceKeys.READER_VERTICAL_SEEKBAR_HEIGHT_PERCENT,
            titleRes = R.string.vertical_seekbar_height,
            categoryRes = R.string.navigation,
        )

    val verticalSeekbarSide =
        item(
            key = PreferenceKeys.READER_VERTICAL_SEEKBAR_DOCK_LEFT,
            titleRes = R.string.vertical_seekbar_dock_left,
            categoryRes = R.string.navigation,
        )

    val preload =
        item(
            key = PreferenceKeys.PRELOAD_SIZE,
            titleRes = R.string.page_preload_amount,
            categoryRes = R.string.downloading,
            summaryRes = R.string.amount_of_pages_to_preload,
        )

    val longTap =
        item(
            key = PreferenceKeys.READ_WITH_LONG_TAP,
            titleRes = R.string.show_on_long_press,
            categoryRes = R.string.actions,
        )

    val savePagesSeparately =
        item(
            key = "create_folder_per_manga",
            titleRes = R.string.save_pages_separately,
            categoryRes = R.string.actions,
            summaryRes = R.string.create_folders_by_manga_title,
        )

    val all: List<SettingsItem> =
        listOf(
            readingMode,
            doubleTapSpeed,
            pageTransitions,
            bottomButtons,
            orientation,
            background,
            fullscreen,
            keepScreenOn,
            hdr,
            lut,
            showPageNumber,
            landscapeCutout,
            flash,
            flashDuration,
            flashInterval,
            flashColor,
            autoScrollSpeed,
            autoFlipInterval,
            automationDuration,
            skipRead,
            skipFiltered,
            skipDupe,
            chapterTransition,
            pagerTapZones,
            pagerInvertTaps,
            scaleType,
            pagerCutout,
            landscapeZoom,
            zoomStart,
            pagerCropBorders,
            navigateToPan,
            pageLayout,
            automaticSplits,
            invertDoublePages,
            webtoonTapZones,
            webtoonInvertTaps,
            hideThreshold,
            webtoonCropBorders,
            sidePadding,
            webtoonPageLayout,
            webtoonInvertDoublePages,
            zoomOut,
            pageGap,
            disableZoom,
            volumeKeys,
            invertVolumeKeys,
            verticalSeekbar,
            verticalSeekbarHeight,
            verticalSeekbarSide,
            preload,
            longTap,
            savePagesSeparately,
        )

    private fun general(
        key: String,
        @StringRes titleRes: Int,
    ) = item(key = key, titleRes = titleRes, categoryRes = R.string.settings_general)

    private fun display(
        key: String,
        @StringRes titleRes: Int,
    ) = item(key = key, titleRes = titleRes, categoryRes = R.string.display)

    private fun reading(
        key: String,
        @StringRes titleRes: Int,
    ) = item(key = key, titleRes = titleRes, categoryRes = R.string.reading)

    private fun paged(
        key: String,
        @StringRes titleRes: Int,
    ) = item(key = key, titleRes = titleRes, categoryRes = R.string.paged)

    private fun longStrip(
        key: String,
        @StringRes titleRes: Int,
    ) = item(key = key, titleRes = titleRes, categoryRes = R.string.long_strip)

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
        tabRes = R.string.manga,
    )
}
