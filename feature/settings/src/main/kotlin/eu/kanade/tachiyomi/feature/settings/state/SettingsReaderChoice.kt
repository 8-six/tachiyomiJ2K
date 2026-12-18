package eu.kanade.tachiyomi.feature.settings.state

/**
 * The list rows of Settings > Reader, with J2K's stored default of each. The tap inversion, flash color and hide
 * threshold rows store an enum; here they hold its ordinal.
 */
enum class SettingsReaderChoice(
    val item: SettingsItem,
    val default: Int,
) {
    READING_MODE(SettingsReaderItems.readingMode, default = 2),
    DOUBLE_TAP_SPEED(SettingsReaderItems.doubleTapSpeed, default = 500),
    ORIENTATION(SettingsReaderItems.orientation, default = 8),
    BACKGROUND(SettingsReaderItems.background, default = 2),
    LANDSCAPE_CUTOUT(SettingsReaderItems.landscapeCutout, default = 0),
    FLASH_DURATION(SettingsReaderItems.flashDuration, default = 100),
    FLASH_INTERVAL(SettingsReaderItems.flashInterval, default = 1),
    FLASH_COLOR(SettingsReaderItems.flashColor, default = 0),
    AUTO_SCROLL_SPEED(SettingsReaderItems.autoScrollSpeed, default = 5),
    AUTO_FLIP_INTERVAL(SettingsReaderItems.autoFlipInterval, default = 5),
    AUTOMATION_DURATION(SettingsReaderItems.automationDuration, default = 0),
    PAGER_TAP_ZONES(SettingsReaderItems.pagerTapZones, default = 0),
    PAGER_INVERT_TAPS(SettingsReaderItems.pagerInvertTaps, default = 0),
    SCALE_TYPE(SettingsReaderItems.scaleType, default = 1),
    PAGER_CUTOUT(SettingsReaderItems.pagerCutout, default = 0),
    ZOOM_START(SettingsReaderItems.zoomStart, default = 1),
    PAGE_LAYOUT(SettingsReaderItems.pageLayout, default = 2),
    WEBTOON_TAP_ZONES(SettingsReaderItems.webtoonTapZones, default = 0),
    WEBTOON_INVERT_TAPS(SettingsReaderItems.webtoonInvertTaps, default = 0),
    HIDE_THRESHOLD(SettingsReaderItems.hideThreshold, default = 2),
    SIDE_PADDING(SettingsReaderItems.sidePadding, default = 0),
    WEBTOON_PAGE_LAYOUT(SettingsReaderItems.webtoonPageLayout, default = 0),
    PAGE_GAP(SettingsReaderItems.pageGap, default = 0),
    VERTICAL_SEEKBAR_HEIGHT(SettingsReaderItems.verticalSeekbarHeight, default = 65),
    VERTICAL_SEEKBAR_SIDE(SettingsReaderItems.verticalSeekbarSide, default = 0),
    PRELOAD(SettingsReaderItems.preload, default = 6),
}
