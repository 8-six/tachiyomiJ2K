package eu.kanade.tachiyomi.feature.reader.manga.state

import eu.kanade.tachiyomi.core.preferences.Preferences

/** One row of J2K's reader sheet about what surrounds the page, saved to its J2K preference. */
sealed interface DisplaySettingChange {
    data class Background(
        val background: ReaderBackground,
    ) : DisplaySettingChange

    data class PageNumber(
        val isShown: Boolean,
    ) : DisplaySettingChange

    data class Fullscreen(
        val isFullscreen: Boolean,
    ) : DisplaySettingChange

    data class KeepScreenOn(
        val isKept: Boolean,
    ) : DisplaySettingChange

    data class TransitionAlwaysShown(
        val isShown: Boolean,
    ) : DisplaySettingChange

    data class PageTransitions(
        val isAnimated: Boolean,
    ) : DisplaySettingChange

    data class PanNavigation(
        val isPanned: Boolean,
    ) : DisplaySettingChange

    data class LandscapeZoomed(
        val isZoomed: Boolean,
    ) : DisplaySettingChange

    data class Cutout(
        val behavior: CutoutBehavior,
    ) : DisplaySettingChange

    data class LandscapeCutout(
        val behavior: CutoutBehavior,
    ) : DisplaySettingChange

    /** Where the vertical page seekbar replaces the horizontal one, and where it stands. */
    sealed interface Seekbar : DisplaySettingChange

    data class SeekbarMode(
        val mode: ReadingMode,
        val isVertical: Boolean,
    ) : Seekbar

    data class SeekbarHeight(
        val percent: Int,
    ) : Seekbar

    data class SeekbarDockedLeft(
        val isLeft: Boolean,
    ) : Seekbar
}

fun MangaReaderSettings.with(change: DisplaySettingChange): MangaReaderSettings =
    when (change) {
        is DisplaySettingChange.Background -> copy(background = change.background)
        is DisplaySettingChange.PageNumber -> copy(isPageNumberShown = change.isShown)
        is DisplaySettingChange.Fullscreen -> copy(isFullscreen = change.isFullscreen)
        is DisplaySettingChange.KeepScreenOn -> copy(isKeepScreenOn = change.isKept)
        is DisplaySettingChange.TransitionAlwaysShown -> copy(isTransitionAlwaysShown = change.isShown)
        is DisplaySettingChange.PageTransitions -> copy(isPageTransitionAnimated = change.isAnimated)
        is DisplaySettingChange.PanNavigation -> copy(isPanNavigated = change.isPanned)
        is DisplaySettingChange.LandscapeZoomed -> copy(isLandscapeZoomed = change.isZoomed)
        is DisplaySettingChange.Cutout -> copy(cutoutBehavior = change.behavior)
        is DisplaySettingChange.LandscapeCutout -> copy(landscapeCutoutBehavior = change.behavior)
        is DisplaySettingChange.Seekbar -> withSeekbar(change)
    }

private fun MangaReaderSettings.withSeekbar(change: DisplaySettingChange.Seekbar): MangaReaderSettings =
    when (change) {
        is DisplaySettingChange.SeekbarMode -> {
            val modes =
                if (change.isVertical) {
                    verticalSeekbarModes + change.mode
                } else {
                    verticalSeekbarModes -
                        change.mode
                }

            copy(verticalSeekbarModes = modes)
        }

        is DisplaySettingChange.SeekbarHeight -> {
            copy(verticalSeekbarHeightPercent = change.percent)
        }

        is DisplaySettingChange.SeekbarDockedLeft -> {
            copy(isVerticalSeekbarDockedLeft = change.isLeft)
        }
    }

/** Writes SharedPreferences, so call it off the main thread. */
fun Preferences.save(change: DisplaySettingChange) {
    when (change) {
        is DisplaySettingChange.Background -> readerTheme().set(change.background.prefValue)
        is DisplaySettingChange.PageNumber -> showPageNumber().set(change.isShown)
        is DisplaySettingChange.Fullscreen -> fullscreen().set(change.isFullscreen)
        is DisplaySettingChange.KeepScreenOn -> keepScreenOn().set(change.isKept)
        is DisplaySettingChange.TransitionAlwaysShown -> alwaysShowChapterTransition().set(change.isShown)
        is DisplaySettingChange.PageTransitions -> pageTransitions().set(change.isAnimated)
        is DisplaySettingChange.PanNavigation -> navigateToPan().set(change.isPanned)
        is DisplaySettingChange.LandscapeZoomed -> landscapeZoom().set(change.isZoomed)
        is DisplaySettingChange.Cutout -> pagerCutoutBehavior().set(change.behavior.ordinal)
        is DisplaySettingChange.LandscapeCutout -> landscapeCutoutBehavior().set(change.behavior.ordinal)
        is DisplaySettingChange.Seekbar -> saveSeekbar(change)
    }
}

private fun Preferences.saveSeekbar(change: DisplaySettingChange.Seekbar) {
    when (change) {
        is DisplaySettingChange.SeekbarMode -> {
            val stored = readerVerticalSeekbarModes()
            val flag = change.mode.flagValue.toString()

            stored.set(if (change.isVertical) stored.get() + flag else stored.get() - flag)
        }

        is DisplaySettingChange.SeekbarHeight -> {
            readerVerticalSeekbarHeightPercent().set(change.percent)
        }

        is DisplaySettingChange.SeekbarDockedLeft -> {
            readerVerticalSeekbarDockLeft().set(change.isLeft)
        }
    }
}
