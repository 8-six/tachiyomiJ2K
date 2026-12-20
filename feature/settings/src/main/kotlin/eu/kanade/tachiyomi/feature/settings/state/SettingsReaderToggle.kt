package eu.kanade.tachiyomi.feature.settings.state

/** The switches of Settings > Reader, with J2K's default of each. */
enum class SettingsReaderToggle(
    val item: SettingsItem,
    val isOnByDefault: Boolean,
) {
    PAGE_TRANSITIONS(SettingsReaderItems.pageTransitions, isOnByDefault = true),
    FULLSCREEN(SettingsReaderItems.fullscreen, isOnByDefault = true),
    KEEP_SCREEN_ON(SettingsReaderItems.keepScreenOn, isOnByDefault = true),

    // J2K's page showed this on until set, but its reader read it off; the row shows what the reader does.
    HDR(SettingsReaderItems.hdr, isOnByDefault = false),
    SHOW_PAGE_NUMBER(SettingsReaderItems.showPageNumber, isOnByDefault = true),
    FLASH(SettingsReaderItems.flash, isOnByDefault = false),
    SKIP_READ(SettingsReaderItems.skipRead, isOnByDefault = false),
    SKIP_FILTERED(SettingsReaderItems.skipFiltered, isOnByDefault = true),
    SKIP_DUPE(SettingsReaderItems.skipDupe, isOnByDefault = false),
    ALWAYS_SHOW_CHAPTER_TRANSITION(SettingsReaderItems.chapterTransition, isOnByDefault = true),
    PAGER_CROP_BORDERS(SettingsReaderItems.pagerCropBorders, isOnByDefault = false),
    LANDSCAPE_ZOOM(SettingsReaderItems.landscapeZoom, isOnByDefault = false),
    NAVIGATE_TO_PAN(SettingsReaderItems.navigateToPan, isOnByDefault = true),
    AUTOMATIC_SPLITS(SettingsReaderItems.automaticSplits, isOnByDefault = false),
    INVERT_DOUBLE_PAGES(SettingsReaderItems.invertDoublePages, isOnByDefault = false),
    WEBTOON_CROP_BORDERS(SettingsReaderItems.webtoonCropBorders, isOnByDefault = false),
    WEBTOON_INVERT_DOUBLE_PAGES(SettingsReaderItems.webtoonInvertDoublePages, isOnByDefault = false),
    ZOOM_OUT(SettingsReaderItems.zoomOut, isOnByDefault = false),
    DISABLE_ZOOM(SettingsReaderItems.disableZoom, isOnByDefault = false),
    VOLUME_KEYS(SettingsReaderItems.volumeKeys, isOnByDefault = false),
    INVERT_VOLUME_KEYS(SettingsReaderItems.invertVolumeKeys, isOnByDefault = false),
    LONG_TAP(SettingsReaderItems.longTap, isOnByDefault = true),
    SAVE_PAGES_SEPARATELY(SettingsReaderItems.savePagesSeparately, isOnByDefault = false),
}
