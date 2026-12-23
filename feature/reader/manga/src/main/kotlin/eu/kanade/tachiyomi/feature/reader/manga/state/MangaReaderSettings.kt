package eu.kanade.tachiyomi.feature.reader.manga.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.preferences.FlashColor
import eu.kanade.tachiyomi.core.preferences.PreferenceValues
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.preferences.TappingInvertMode
import eu.kanade.tachiyomi.feature.reader.shared.ReaderOrientation

// J2K's defaults for the automation and flash preferences.
private const val DEFAULT_AUTO_SCROLL_SPEED = 5
private const val DEFAULT_AUTO_FLIP_SECONDS = 5
private const val DEFAULT_FLASH_MILLIS = 100
private const val DEFAULT_VERTICAL_SEEKBAR_HEIGHT_PERCENT = 65

// J2K's default buttons.
private val DEFAULT_BOTTOM_BUTTONS =
    listOf(
        ReaderBottomButton.VIEW_CHAPTERS,
        ReaderBottomButton.WEBVIEW,
        ReaderBottomButton.CROP_BORDERS_WEBTOON,
        ReaderBottomButton.PAGE_LAYOUT,
    )

private val DEFAULT_VERTICAL_SEEKBAR_MODES = setOf(ReadingMode.WEBTOON, ReadingMode.CONTINUOUS_VERTICAL)

/** J2K's `webtoon_page_layout` value for splitting wide pages; 0 keeps them whole. */
internal const val WEBTOON_SPLIT_PAGES = 1

/** The reader preferences one session reads when it opens, with J2K's keys and defaults. */
@Immutable
data class MangaReaderSettings(
    val defaultReadingMode: Int = ReadingMode.RIGHT_TO_LEFT.flagValue,
    val defaultOrientation: Int = ReaderOrientation.FREE.flagValue,
    val pagerNavigation: Int = 0,
    val webtoonNavigation: Int = 0,
    /** `reader_navigation_overlay_new_user`: the paged tap zones were never shown. */
    val isPagerZonesIntroPending: Boolean = false,
    /** `reader_navigation_overlay_new_user_webtoon`: the long strip tap zones were never shown. */
    val isStripZonesIntroPending: Boolean = false,
    val pagerInvert: TappingInvertMode = TappingInvertMode.NONE,
    val webtoonInvert: TappingInvertMode = TappingInvertMode.NONE,
    val isVolumeKeysEnabled: Boolean = false,
    val isVolumeKeysInverted: Boolean = false,
    val isPageNumberShown: Boolean = true,
    val isFullscreen: Boolean = true,
    val isKeepScreenOn: Boolean = true,
    val isPageTransitionAnimated: Boolean = true,
    val bottomButtons: List<ReaderBottomButton> = DEFAULT_BOTTOM_BUTTONS,
    /** `reader_vertical_seekbar_modes`: the reading modes whose page seekbar runs down the side of the screen. */
    val verticalSeekbarModes: Set<ReadingMode> = DEFAULT_VERTICAL_SEEKBAR_MODES,
    val isVerticalSeekbarDockedLeft: Boolean = false,
    /** The vertical bar's share of the height between the top and bottom bars. */
    val verticalSeekbarHeightPercent: Int = DEFAULT_VERTICAL_SEEKBAR_HEIGHT_PERCENT,
    val hideThreshold: Int = PreferenceValues.ReaderHideThreshold.LOW.threshold,
    val webtoonSidePadding: Int = 0,
    val webtoonPageGap: Int = 0,
    val cutoutBehavior: CutoutBehavior = CutoutBehavior.PAD,
    /** `landscape_cutout_behavior`: what the reader does around the cutout while the phone is on its side. */
    val landscapeCutoutBehavior: CutoutBehavior = CutoutBehavior.PAD,
    val background: ReaderBackground = ReaderBackground.THEME,
    val pageScale: PageScale = PageScale.FIT_SCREEN,
    /** `landscape_zoom`: a wide page in a portrait paged viewer starts zoomed to the viewer's height. */
    val isLandscapeZoomed: Boolean = false,
    /** `always_show_chapter_transition`: off, J2K goes straight into the next chapter when none are missing. */
    val isTransitionAlwaysShown: Boolean = true,
    val isReadSkipped: Boolean = false,
    val isDuplicateSkipped: Boolean = false,
    /** `navigate_pan`: a tap at the side of a zoomed page pans across it before it turns the page. */
    val isPanNavigated: Boolean = true,
    /** `skip_filtered`: moving between chapters skips the ones the entry's list filters hide. */
    val isFilteredSkipped: Boolean = true,
    /** `pref_double_tap_anim_speed`: how long the double tap zoom takes, in milliseconds. */
    val doubleTapMillis: Int = 500,
    val pageLayout: PageLayout = PageLayout.AUTOMATIC,
    val isDoublePageInverted: Boolean = false,
    val isWidePageSplit: Boolean = false,
    val isBorderCropped: Boolean = false,
    val isWebtoonBorderCropped: Boolean = false,
    val isWebtoonSplit: Boolean = false,
    val isWebtoonDoublePageInverted: Boolean = false,
    val isWebtoonZoomOutEnabled: Boolean = false,
    val isWebtoonPinchZoomDisabled: Boolean = false,
    val zoomStart: ZoomStart = ZoomStart.AUTOMATIC,
    val isCustomBrightness: Boolean = false,
    val customBrightness: Int = 0,
    val isColorFilterEnabled: Boolean = false,
    val colorFilterValue: Int = 0,
    val colorFilterMode: ColorFilterMode = ColorFilterMode.DEFAULT,
    val isGrayscale: Boolean = false,
    val isColorInverted: Boolean = false,
    val colorPreset: ColorPreset = ColorPreset.NONE,
    val contrast: Int = 0,
    val sharpen: Int = 0,
    val isLutEnabled: Boolean = false,
    /** The chosen `.cube` file's name; blank until one was chosen. */
    val lutName: String = "",
    val isHdr: Boolean = false,
    val autoScrollSpeed: Int = DEFAULT_AUTO_SCROLL_SPEED,
    val autoFlipInterval: Int = DEFAULT_AUTO_FLIP_SECONDS,
    val automationDuration: Int = 0,
    val isFlashOnPageChange: Boolean = false,
    val flashDurationMillis: Int = DEFAULT_FLASH_MILLIS,
    val flashPageInterval: Int = 1,
    val flashColor: FlashColor = FlashColor.BLACK,
    /** `reader_long_tap`: a long press opens the page actions even while the menu is hidden. */
    val isLongTapEnabled: Boolean = true,
) {
    companion object {
        /** Reads SharedPreferences, so call it off the main thread. */
        fun read(preferences: Preferences): MangaReaderSettings =
            MangaReaderSettings(
                defaultReadingMode = preferences.defaultReadingMode().get(),
                defaultOrientation = preferences.defaultOrientationType().get(),
                pagerNavigation = preferences.navigationModePager().get(),
                webtoonNavigation = preferences.navigationModeWebtoon().get(),
                pagerInvert = preferences.pagerNavInverted().get(),
                webtoonInvert = preferences.webtoonNavInverted().get(),
                isVolumeKeysEnabled = preferences.readWithVolumeKeys().get(),
                isVolumeKeysInverted = preferences.readWithVolumeKeysInverted().get(),
                isPageNumberShown = preferences.showPageNumber().get(),
                isFullscreen = preferences.fullscreen().get(),
                isKeepScreenOn = preferences.keepScreenOn().get(),
                isPageTransitionAnimated = preferences.pageTransitions().get(),
                bottomButtons = ReaderBottomButton.fromPreference(preferences.readerBottomButtons().get()),
                verticalSeekbarModes = verticalSeekbarModes(preferences.readerVerticalSeekbarModes().get()),
                isVerticalSeekbarDockedLeft = preferences.readerVerticalSeekbarDockLeft().get(),
                verticalSeekbarHeightPercent = preferences.readerVerticalSeekbarHeightPercent().get(),
                hideThreshold = preferences.webtoonReaderHideThreshold().get().threshold,
                webtoonSidePadding = preferences.webtoonSidePadding().get(),
                webtoonPageGap = preferences.webtoonPageGap().get(),
                cutoutBehavior = CutoutBehavior.fromPreference(preferences.pagerCutoutBehavior().get()),
                landscapeCutoutBehavior = CutoutBehavior.fromPreference(preferences.landscapeCutoutBehavior().get()),
                background = ReaderBackground.fromPreference(preferences.readerTheme().get()),
                pageScale = PageScale.fromPreference(preferences.imageScaleType().get()),
                doubleTapMillis = preferences.doubleTapAnimSpeed().get(),
                pageLayout = PageLayout.fromPreference(preferences.pageLayout().get()),
                isDoublePageInverted = preferences.invertDoublePages().get(),
                isWidePageSplit = preferences.automaticSplitsPage().get(),
                isBorderCropped = preferences.cropBorders().get(),
                isWebtoonBorderCropped = preferences.cropBordersWebtoon().get(),
                isWebtoonSplit = preferences.webtoonPageLayout().get() == WEBTOON_SPLIT_PAGES,
                isWebtoonDoublePageInverted = preferences.webtoonInvertDoublePages().get(),
                isWebtoonZoomOutEnabled = preferences.webtoonEnableZoomOut().get(),
                isWebtoonPinchZoomDisabled = preferences.webtoonDisableZoom().get(),
                zoomStart = ZoomStart.fromPreference(preferences.zoomStart().get()),
                isCustomBrightness = preferences.customBrightness().get(),
                customBrightness = preferences.customBrightnessValue().get(),
                isColorFilterEnabled = preferences.colorFilter().get(),
                colorFilterValue = preferences.colorFilterValue().get(),
                colorFilterMode = ColorFilterMode.fromPreference(preferences.colorFilterMode().get()),
                isGrayscale = preferences.grayscale().get(),
                isColorInverted = preferences.invertedColors().get(),
                colorPreset = ColorPreset.fromPreference(preferences.readerColorPreset().get()),
                contrast = preferences.readerContrast().get().coerceIn(ReaderColorMatrix.CONTRAST_RANGE),
                sharpen = preferences.readerSharpen().get().coerceIn(SHARPEN_RANGE),
                isLutEnabled = preferences.readerLutEnabled().get(),
                lutName = preferences.readerLutName().get(),
                isHdr = preferences.readerHdr().get(),
                autoScrollSpeed = preferences.autoScrollSpeed().get(),
                autoFlipInterval = preferences.autoFlipInterval().get(),
                automationDuration = preferences.automationDuration().get(),
                isFlashOnPageChange = preferences.flashOnPageChange().get(),
                flashDurationMillis = preferences.flashDurationMillis().get(),
                flashPageInterval = preferences.flashPageInterval().get(),
                flashColor = preferences.flashColor().get(),
                isLongTapEnabled = preferences.readWithLongTap().get(),
            ).withChapterMoves(preferences).withLandscapeZoom(preferences).withZonesIntro(preferences)

        private fun MangaReaderSettings.withZonesIntro(preferences: Preferences): MangaReaderSettings =
            copy(
                isPagerZonesIntroPending = preferences.showNavigationOverlayNewUser().get(),
                isStripZonesIntroPending = preferences.showNavigationOverlayNewUserWebtoon().get(),
            )

        // How moving between chapters and tapping the sides of a zoomed page behave.
        private fun MangaReaderSettings.withChapterMoves(preferences: Preferences): MangaReaderSettings =
            copy(
                isTransitionAlwaysShown = preferences.alwaysShowChapterTransition().get(),
                isReadSkipped = preferences.skipRead().get(),
                isDuplicateSkipped = preferences.skipDupe().get(),
                isFilteredSkipped = preferences.skipFiltered().get(),
                isPanNavigated = preferences.navigateToPan().get(),
            )

        // Kept out of read() so the preference reads stay within the method-length limit.
        private fun MangaReaderSettings.withLandscapeZoom(preferences: Preferences): MangaReaderSettings =
            copy(isLandscapeZoomed = preferences.landscapeZoom().get())

        // J2K stores the modes as ReadingModeType flags in strings.
        private fun verticalSeekbarModes(stored: Set<String>): Set<ReadingMode> =
            stored.mapNotNull { value -> value.toIntOrNull()?.let(ReadingMode::fromFlag) }.toSet()
    }
}

/** The cutout behavior for the phone's current orientation. */
fun MangaReaderSettings.cutoutFor(isLandscape: Boolean): CutoutBehavior =
    if (isLandscape) landscapeCutoutBehavior else cutoutBehavior
