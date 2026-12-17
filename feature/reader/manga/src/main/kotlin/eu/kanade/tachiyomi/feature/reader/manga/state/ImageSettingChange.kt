package eu.kanade.tachiyomi.feature.reader.manga.state

import eu.kanade.tachiyomi.core.preferences.Preferences

/** One paged image setting the reader sheet changes, saved to its J2K preference. */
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
}

fun MangaReaderSettings.with(change: ImageSettingChange): MangaReaderSettings =
    when (change) {
        is ImageSettingChange.Layout -> copy(pageLayout = change.layout)
        is ImageSettingChange.DoublePagesInverted -> copy(isDoublePageInverted = change.isInverted)
        is ImageSettingChange.WidePagesSplit -> copy(isWidePageSplit = change.isSplit)
        is ImageSettingChange.BordersCropped -> copy(isBorderCropped = change.isCropped)
        is ImageSettingChange.Scale -> copy(pageScale = change.scale)
        is ImageSettingChange.Start -> copy(zoomStart = change.start)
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
    }
}
