package eu.kanade.tachiyomi.feature.reader.manga.state

import eu.kanade.tachiyomi.core.preferences.Preferences

/** One paged or long strip image setting the reader sheet changes, saved to its J2K preference. */
sealed interface ImageSettingChange {
    data class Layout(
        val layout: PageLayout,
    ) : ImageSettingChange

    data class DoublePagesInverted(
        val isInverted: Boolean,
    ) : ImageSettingChange

    data class WidePagesSplit(
        val isSplit: Boolean,
    ) : ImageSettingChange

    data class BordersCropped(
        val isCropped: Boolean,
    ) : ImageSettingChange

    data class Scale(
        val scale: PageScale,
    ) : ImageSettingChange

    data class Start(
        val start: ZoomStart,
    ) : ImageSettingChange

    /** `crop_borders_webtoon`, which J2K's long strip without gaps reads. */
    data class WebtoonBordersCropped(
        val isCropped: Boolean,
    ) : ImageSettingChange

    data class WebtoonSplit(
        val isSplit: Boolean,
    ) : ImageSettingChange

    data class WebtoonDoublePagesInverted(
        val isInverted: Boolean,
    ) : ImageSettingChange

    /** The long strip's zoom switches. */
    sealed interface WebtoonZoom : ImageSettingChange

    /** `webtoon_enable_zoom_out`: the strip can be pinched down to half its width to see more of it at once. */
    data class WebtoonZoomOut(
        val isEnabled: Boolean,
    ) : WebtoonZoom

    /** `webtoon_disable_zoom`: J2K turns off only the pinch; double tap still zooms. */
    data class WebtoonPinchZoomDisabled(
        val isDisabled: Boolean,
    ) : WebtoonZoom

    /** A percent of the screen width on each side of the strip. */
    data class SidePadding(
        val percent: Int,
    ) : ImageSettingChange

    /** Dp between two pages of the strip. */
    data class PageGap(
        val dp: Int,
    ) : ImageSettingChange
}

fun MangaReaderSettings.with(change: ImageSettingChange): MangaReaderSettings =
    when (change) {
        is ImageSettingChange.Layout -> copy(pageLayout = change.layout)
        is ImageSettingChange.DoublePagesInverted -> copy(isDoublePageInverted = change.isInverted)
        is ImageSettingChange.WidePagesSplit -> copy(isWidePageSplit = change.isSplit)
        is ImageSettingChange.BordersCropped -> copy(isBorderCropped = change.isCropped)
        is ImageSettingChange.Scale -> copy(pageScale = change.scale)
        is ImageSettingChange.Start -> copy(zoomStart = change.start)
        is ImageSettingChange.WebtoonBordersCropped -> copy(isWebtoonBorderCropped = change.isCropped)
        is ImageSettingChange.WebtoonSplit -> copy(isWebtoonSplit = change.isSplit)
        is ImageSettingChange.WebtoonDoublePagesInverted -> copy(isWebtoonDoublePageInverted = change.isInverted)
        is ImageSettingChange.WebtoonZoomOut -> copy(isWebtoonZoomOutEnabled = change.isEnabled)
        is ImageSettingChange.WebtoonPinchZoomDisabled -> copy(isWebtoonPinchZoomDisabled = change.isDisabled)
        is ImageSettingChange.SidePadding -> copy(webtoonSidePadding = change.percent)
        is ImageSettingChange.PageGap -> copy(webtoonPageGap = change.dp)
    }

/** Writes SharedPreferences, so call it off the main thread. */
fun Preferences.save(change: ImageSettingChange) {
    when (change) {
        is ImageSettingChange.Layout -> pageLayout().set(change.layout.prefValue)
        is ImageSettingChange.DoublePagesInverted -> invertDoublePages().set(change.isInverted)
        is ImageSettingChange.WidePagesSplit -> automaticSplitsPage().set(change.isSplit)
        is ImageSettingChange.BordersCropped -> cropBorders().set(change.isCropped)
        is ImageSettingChange.Scale -> imageScaleType().set(change.scale.prefValue)
        is ImageSettingChange.Start -> zoomStart().set(change.start.prefValue)
        is ImageSettingChange.WebtoonBordersCropped -> cropBordersWebtoon().set(change.isCropped)
        is ImageSettingChange.WebtoonSplit -> webtoonPageLayout().set(if (change.isSplit) WEBTOON_SPLIT_PAGES else 0)
        is ImageSettingChange.WebtoonDoublePagesInverted -> webtoonInvertDoublePages().set(change.isInverted)
        is ImageSettingChange.WebtoonZoom -> saveZoom(change)
        is ImageSettingChange.SidePadding -> webtoonSidePadding().set(change.percent)
        is ImageSettingChange.PageGap -> webtoonPageGap().set(change.dp)
    }
}

private fun Preferences.saveZoom(change: ImageSettingChange.WebtoonZoom) {
    when (change) {
        is ImageSettingChange.WebtoonZoomOut -> webtoonEnableZoomOut().set(change.isEnabled)
        is ImageSettingChange.WebtoonPinchZoomDisabled -> webtoonDisableZoom().set(change.isDisabled)
    }
}
