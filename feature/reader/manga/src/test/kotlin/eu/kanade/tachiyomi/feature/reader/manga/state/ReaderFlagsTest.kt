package eu.kanade.tachiyomi.feature.reader.manga.state

import eu.kanade.tachiyomi.feature.reader.shared.ReaderOrientation
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ReaderFlagsTest {
    @Test
    fun `reading mode comes from the work, then the default, then right to left`() {
        assertEquals(ReadingMode.WEBTOON, ReadingMode.resolve(viewerFlags = 4, defaultMode = 1))
        assertEquals(ReadingMode.LEFT_TO_RIGHT, ReadingMode.resolve(viewerFlags = 0, defaultMode = 1))
        assertEquals(ReadingMode.RIGHT_TO_LEFT, ReadingMode.resolve(viewerFlags = 7, defaultMode = 0))
        assertEquals(0b100_011, ReadingMode.withMode(viewerFlags = 0b100_101, mode = ReadingMode.VERTICAL))
        assertEquals(0b100_000, ReadingMode.withMode(viewerFlags = 0b100_101, mode = null))
    }

    @Test
    fun `orientation sits above the reading mode bits`() {
        assertEquals(ReaderOrientation.LANDSCAPE, ReaderOrientation.resolve(viewerFlags = 3 shl 3, defaultFlag = 8))
        assertEquals(ReaderOrientation.FREE, ReaderOrientation.resolve(viewerFlags = 2, defaultFlag = 8))
        assertEquals(ReaderOrientation.FREE, ReaderOrientation.resolve(viewerFlags = 0, defaultFlag = 0))
        assertEquals(
            5 shl 3 or 2,
            ReaderOrientation
                .withOrientation(viewerFlags = 1 shl 3 or 2, orientation = ReaderOrientation.LOCKED_LANDSCAPE),
        )
    }

    @Test
    fun `settings read J2K's defaults`() {
        val settings = MangaReaderSettings.read(testPreferences())

        assertEquals(
            MangaReaderSettings(
                background = ReaderBackground.SMART_PAGE,
                isPagerZonesIntroPending = true,
                isStripZonesIntroPending = true,
            ),
            settings,
        )
        // J2K's chapter list button has no shortcut here, so its default leaves WebView, the strip crop and layout.
        assertEquals(
            listOf(
                ReaderBottomButton.VIEW_CHAPTERS,
                ReaderBottomButton.WEBVIEW,
                ReaderBottomButton.CROP_BORDERS_WEBTOON,
                ReaderBottomButton.PAGE_LAYOUT,
            ),
            settings.bottomButtons,
        )
        assertEquals(setOf(ReadingMode.WEBTOON, ReadingMode.CONTINUOUS_VERTICAL), settings.verticalSeekbarModes)
        assertEquals(65, settings.verticalSeekbarHeightPercent)
        assertEquals(false, settings.isVerticalSeekbarDockedLeft)
    }

    @Test
    fun `settings follow the stored preferences`() {
        val preferences = testPreferences()

        preferences.defaultReadingMode().set(ReadingMode.WEBTOON.flagValue)
        preferences.readWithVolumeKeys().set(true)
        preferences.readerTheme().set(1)
        preferences.webtoonSidePadding().set(10)
        preferences.readerBottomButtons().set(setOf("rot", "wb"))

        val settings = MangaReaderSettings.read(preferences)

        assertEquals(ReadingMode.WEBTOON.flagValue, settings.defaultReadingMode)
        assertEquals(true, settings.isVolumeKeysEnabled)
        assertEquals(ReaderBackground.BLACK, settings.background)
        assertEquals(10, settings.webtoonSidePadding)
        assertEquals(listOf(ReaderBottomButton.WEBVIEW, ReaderBottomButton.ROTATION), settings.bottomButtons)
    }

    @Test
    fun `the vertical bar follows j2k's modes, side and height`() {
        val preferences = testPreferences()

        preferences.readerVerticalSeekbarModes().set(setOf("1", "9", "x"))
        preferences.readerVerticalSeekbarDockLeft().set(true)
        preferences.readerVerticalSeekbarHeightPercent().set(80)

        val settings = MangaReaderSettings.read(preferences)

        assertEquals(setOf(ReadingMode.LEFT_TO_RIGHT), settings.verticalSeekbarModes)
        assertEquals(true, settings.isVerticalSeekbarDockedLeft)
        assertEquals(80, settings.verticalSeekbarHeightPercent)
    }

    @Test
    fun `each bottom button shows only in the viewers j2k shows it in`() {
        val paged = ReadingMode.RIGHT_TO_LEFT
        val strip = ReadingMode.WEBTOON

        assertEquals(true, ReaderBottomButton.CROP_BORDERS_PAGED.isShownIn(paged))
        assertEquals(false, ReaderBottomButton.CROP_BORDERS_PAGED.isShownIn(strip))
        assertEquals(true, ReaderBottomButton.CROP_BORDERS_WEBTOON.isShownIn(strip))
        assertEquals(false, ReaderBottomButton.CROP_BORDERS_WEBTOON.isShownIn(paged))
        assertEquals(false, ReaderBottomButton.PAGE_LAYOUT.isShownIn(strip))
        assertEquals(true, ReaderBottomButton.WEBVIEW.isShownIn(strip))
        assertEquals(true, ReaderBottomButton.ROTATION.isShownIn(paged))
    }
}
