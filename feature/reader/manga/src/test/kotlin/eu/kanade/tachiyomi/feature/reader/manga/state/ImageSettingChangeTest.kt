package eu.kanade.tachiyomi.feature.reader.manga.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ImageSettingChangeTest {
    @Test
    fun `defaults follow J2K's preferences`() {
        val settings = MangaReaderSettings.read(testPreferences())

        assertEquals(PageLayout.AUTOMATIC, settings.pageLayout)
        assertEquals(false, settings.isDoublePageInverted)
        assertEquals(false, settings.isWidePageSplit)
        assertEquals(false, settings.isBorderCropped)
        assertEquals(PageScale.FIT_SCREEN, settings.pageScale)
        assertEquals(ZoomStart.AUTOMATIC, settings.zoomStart)
        assertEquals(false, settings.isWebtoonZoomOutEnabled)
        assertEquals(false, settings.isWebtoonPinchZoomDisabled)
    }

    @Test
    fun `every change is saved to its J2K key and read back`() {
        val preferences = testPreferences()
        val changes =
            listOf(
                ImageSettingChange.Layout(PageLayout.DOUBLE_PAGES),
                ImageSettingChange.DoublePagesInverted(isInverted = true),
                ImageSettingChange.WidePagesSplit(isSplit = true),
                ImageSettingChange.BordersCropped(isCropped = true),
                ImageSettingChange.Scale(PageScale.FIT_WIDTH),
                ImageSettingChange.Start(ZoomStart.CENTER),
                ImageSettingChange.WebtoonBordersCropped(isCropped = true),
                ImageSettingChange.WebtoonSplit(isSplit = true),
                ImageSettingChange.WebtoonDoublePagesInverted(isInverted = true),
                ImageSettingChange.WebtoonZoomOut(isEnabled = true),
                ImageSettingChange.WebtoonPinchZoomDisabled(isDisabled = true),
                ImageSettingChange.SidePadding(percent = 15),
                ImageSettingChange.PageGap(dp = 8),
            )

        changes.forEach { change -> preferences.save(change) }

        val expected = changes.fold(MangaReaderSettings()) { settings, change -> settings.with(change) }
        val read = MangaReaderSettings.read(preferences)

        assertEquals(expected.pageLayout, read.pageLayout)
        assertEquals(expected.isDoublePageInverted, read.isDoublePageInverted)
        assertEquals(expected.isWidePageSplit, read.isWidePageSplit)
        assertEquals(expected.isBorderCropped, read.isBorderCropped)
        assertEquals(expected.pageScale, read.pageScale)
        assertEquals(expected.zoomStart, read.zoomStart)
        assertEquals(expected.isWebtoonBorderCropped, read.isWebtoonBorderCropped)
        assertEquals(expected.isWebtoonSplit, read.isWebtoonSplit)
        assertEquals(expected.isWebtoonDoublePageInverted, read.isWebtoonDoublePageInverted)
        assertEquals(expected.isWebtoonZoomOutEnabled, read.isWebtoonZoomOutEnabled)
        assertEquals(expected.isWebtoonPinchZoomDisabled, read.isWebtoonPinchZoomDisabled)
        assertEquals(true, preferences.webtoonEnableZoomOut().get())
        assertEquals(true, preferences.webtoonDisableZoom().get())
        assertEquals(expected.webtoonSidePadding, read.webtoonSidePadding)
        assertEquals(expected.webtoonPageGap, read.webtoonPageGap)
        assertEquals(1, preferences.webtoonPageLayout().get())
        assertEquals(15, preferences.webtoonSidePadding().get())
        assertEquals(8, preferences.webtoonPageGap().get())
        assertEquals(1, preferences.pageLayout().get())
        assertEquals(4, preferences.zoomStart().get())
    }
}
