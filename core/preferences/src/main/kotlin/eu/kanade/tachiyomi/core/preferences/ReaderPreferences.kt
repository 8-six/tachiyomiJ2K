@file:Suppress("TooManyFunctions") // One accessor per J2K preference key in this category.

package eu.kanade.tachiyomi.core.preferences

@Suppress("ComplexInterface") // J2K groups these preference accessors in one interface.
interface ReaderPreferences {
    fun nightMode(): Preference<Int>

    fun themeDarkAmoled(): Preference<Boolean>

    fun lightTheme(): Preference<String>

    fun darkTheme(): Preference<String>

    fun pageTransitions(): Preference<Boolean>

    fun pagerCutoutBehavior(): Preference<Int>

    fun landscapeCutoutBehavior(): Preference<Int>

    fun doubleTapAnimSpeed(): Preference<Int>

    fun showPageNumber(): Preference<Boolean>

    fun fullscreen(): Preference<Boolean>

    fun keepScreenOn(): Preference<Boolean>

    fun readerHdr(): Preference<Boolean>

    fun autoScrollSpeed(): Preference<Int>

    fun autoFlipInterval(): Preference<Int>

    fun automationDuration(): Preference<Int>

    fun flashOnPageChange(): Preference<Boolean>

    fun flashDurationMillis(): Preference<Int>

    fun flashPageInterval(): Preference<Int>

    fun flashColor(): Preference<FlashColor>

    fun customBrightness(): Preference<Boolean>

    fun customBrightnessValue(): Preference<Int>

    fun colorFilter(): Preference<Boolean>

    fun colorFilterValue(): Preference<Int>

    fun colorFilterMode(): Preference<Int>

    fun defaultReadingMode(): Preference<Int>

    fun defaultOrientationType(): Preference<Int>

    fun imageScaleType(): Preference<Int>

    fun zoomStart(): Preference<Int>

    fun readerTheme(): Preference<Int>

    fun cropBorders(): Preference<Boolean>

    fun cropBordersWebtoon(): Preference<Boolean>

    fun navigateToPan(): Preference<Boolean>

    fun landscapeZoom(): Preference<Boolean>

    fun grayscale(): Preference<Boolean>

    fun invertedColors(): Preference<Boolean>

    fun readerColorPreset(): Preference<Int>

    fun readerContrast(): Preference<Int>

    fun readerSharpen(): Preference<Int>

    fun readerLutEnabled(): Preference<Boolean>

    fun readerLutName(): Preference<String>

    fun webtoonSidePadding(): Preference<Int>

    fun webtoonEnableZoomOut(): Preference<Boolean>

    fun webtoonDisableZoom(): Preference<Boolean>

    fun webtoonPageGap(): Preference<Int>

    fun readWithLongTap(): Preference<Boolean>

    fun readWithVolumeKeys(): Preference<Boolean>

    fun readWithVolumeKeysInverted(): Preference<Boolean>

    fun navigationModePager(): Preference<Int>

    fun navigationModeWebtoon(): Preference<Int>

    fun pagerNavInverted(): Preference<TappingInvertMode>

    fun webtoonNavInverted(): Preference<TappingInvertMode>

    fun pageLayout(): Preference<Int>

    fun automaticSplitsPage(): Preference<Boolean>

    fun invertDoublePages(): Preference<Boolean>

    fun webtoonPageLayout(): Preference<Int>

    fun webtoonReaderHideThreshold(): Preference<PreferenceValues.ReaderHideThreshold>

    fun webtoonInvertDoublePages(): Preference<Boolean>

    fun readerBottomButtons(): Preference<Set<String>>

    fun readerVerticalSeekbarModes(): Preference<Set<String>>

    fun readerVerticalSeekbarDockLeft(): Preference<Boolean>

    @Suppress("FunctionNameMaxLength") // J2K preference accessor name is part of the parity contract.
    fun readerVerticalSeekbarHeightPercent(): Preference<Int>

    fun showNavigationOverlayNewUser(): Preference<Boolean>

    @Suppress("FunctionNameMaxLength") // J2K preference accessor name is part of the parity contract.
    fun showNavigationOverlayNewUserWebtoon(): Preference<Boolean>

    fun preloadSize(): Preference<Int>
}
