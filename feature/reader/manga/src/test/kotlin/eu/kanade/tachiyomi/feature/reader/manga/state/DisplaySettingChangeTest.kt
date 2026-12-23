package eu.kanade.tachiyomi.feature.reader.manga.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DisplaySettingChangeTest {
    @Test
    fun `every change is saved to its J2K key and read back`() {
        val preferences = testPreferences()
        val changes =
            listOf(
                DisplaySettingChange.Background(ReaderBackground.GRAY),
                DisplaySettingChange.PageNumber(isShown = false),
                DisplaySettingChange.Fullscreen(isFullscreen = false),
                DisplaySettingChange.KeepScreenOn(isKept = false),
                DisplaySettingChange.TransitionAlwaysShown(isShown = false),
                DisplaySettingChange.PageTransitions(isAnimated = false),
                DisplaySettingChange.PanNavigation(isPanned = false),
                DisplaySettingChange.LandscapeZoomed(isZoomed = true),
                DisplaySettingChange.Cutout(CutoutBehavior.IGNORE),
                DisplaySettingChange.LandscapeCutout(CutoutBehavior.START_EXTENDED),
                DisplaySettingChange.SeekbarMode(ReadingMode.RIGHT_TO_LEFT, isVertical = true),
                DisplaySettingChange.SeekbarMode(ReadingMode.WEBTOON, isVertical = false),
                DisplaySettingChange.SeekbarHeight(percent = 80),
                DisplaySettingChange.SeekbarDockedLeft(isLeft = true),
            )

        changes.forEach { change -> preferences.save(change) }

        val expected = changes.fold(MangaReaderSettings()) { settings, change -> settings.with(change) }

        assertEquals(expected, MangaReaderSettings.read(preferences).copyIgnoringZones(expected))
    }

    @Test
    fun `every background keeps its own stored number`() {
        ReaderBackground.entries.forEach { background ->
            assertEquals(background, ReaderBackground.fromPreference(background.prefValue))
        }
    }

    // The fake store starts with the tap zones intro pending, which no display change touches.
    private fun MangaReaderSettings.copyIgnoringZones(other: MangaReaderSettings) =
        copy(
            isPagerZonesIntroPending = other.isPagerZonesIntroPending,
            isStripZonesIntroPending = other.isStripZonesIntroPending,
        )
}
