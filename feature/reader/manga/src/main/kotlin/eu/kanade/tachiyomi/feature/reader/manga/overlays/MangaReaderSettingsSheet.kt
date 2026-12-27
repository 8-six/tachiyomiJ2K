package eu.kanade.tachiyomi.feature.reader.manga.overlays

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiGroupBreak
import eu.kanade.tachiyomi.core.ui.components.TachiGroupTitle
import eu.kanade.tachiyomi.feature.reader.manga.R
import eu.kanade.tachiyomi.feature.reader.manga.components.labelRes
import eu.kanade.tachiyomi.feature.reader.manga.state.ColorSettingChange
import eu.kanade.tachiyomi.feature.reader.manga.state.DisplaySettingChange
import eu.kanade.tachiyomi.feature.reader.manga.state.ImageSettingChange
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderSettings
import eu.kanade.tachiyomi.feature.reader.manga.state.ReadingMode
import eu.kanade.tachiyomi.feature.reader.manga.state.brightness
import eu.kanade.tachiyomi.feature.reader.shared.ReaderOrientation
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderBrightnessRow
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderChoiceRow
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSettingsPanel
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSettingsSheet
import eu.kanade.tachiyomi.feature.reader.shared.labelRes
import eu.kanade.tachiyomi.feature.reader.shared.lut.CubeLutProblem
import eu.kanade.tachiyomi.feature.reader.shared.R as SharedR

/** What a reader changes most, the settings of the viewer in use and of the screen, then the rest in folds. */
@Composable
internal fun MangaReaderSettingsSheet(
    viewerFlags: Int,
    settings: MangaReaderSettings,
    lutProblem: CubeLutProblem?,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val mode = ReadingMode.resolve(viewerFlags = viewerFlags, defaultMode = settings.defaultReadingMode)
    val onDisplayChange = { change: DisplaySettingChange -> onEvent(MangaReaderEvent.DisplaySettingChanged(change)) }

    ReaderSettingsSheet(
        onDismiss = { onEvent(MangaReaderEvent.SettingsSheetVisibilityChanged(isVisible = false)) },
        modifier = modifier,
    ) {
        ReaderSettingsPanel(
            folds =
                listOf(
                    automationFold(
                        settings = settings,
                        isPaged = mode.isPaged,
                        onChange = { change -> onEvent(MangaReaderEvent.AutomationSettingChanged(change)) },
                    ),
                    seekbarFold(settings = settings, onChange = onDisplayChange),
                    colorFold(
                        settings = settings,
                        lutProblem = lutProblem,
                        onChange = { change -> onEvent(MangaReaderEvent.ColorSettingChanged(change)) },
                        onLutFilePick = { uri -> onEvent(MangaReaderEvent.LutFileChosen(uri)) },
                    ),
                ),
            onOpenSettings = {
                onEvent(MangaReaderEvent.SettingsSheetVisibilityChanged(isVisible = false))
                onEvent(MangaReaderEvent.ReaderSettingsClicked)
            },
        ) {
            SeriesModeRow(viewerFlags = viewerFlags, onEvent = onEvent)
            BrightnessRow(settings = settings, onEvent = onEvent)
            TachiGroupBreak()
            ViewerRows(
                mode = mode,
                orientation = ReaderOrientation.fromFlag(viewerFlags),
                settings = settings,
                onEvent = onEvent,
            )
            TachiGroupTitle(title = stringResource(SharedR.string.reader_display))
            ScreenRows(settings = settings, isPaged = mode.isPaged, onChange = onDisplayChange)
        }
    }
}

@Composable
private fun SeriesModeRow(
    viewerFlags: Int,
    onEvent: (MangaReaderEvent) -> Unit,
) {
    val default = stringResource(SharedR.string.reader_default)

    ReaderChoiceRow(
        label = stringResource(R.string.manga_reader_series_mode),
        options = listOf(null) + ReadingMode.entries,
        selected = ReadingMode.fromFlag(viewerFlags),
        optionLabel = { option -> option?.let { stringResource(it.labelRes()) } ?: default },
        onSelect = { option -> onEvent(MangaReaderEvent.ReadingModeSelected(option)) },
    )
}

@Composable
private fun BrightnessRow(
    settings: MangaReaderSettings,
    onEvent: (MangaReaderEvent) -> Unit,
) {
    ReaderBrightnessRow(
        brightness = settings.brightness,
        onChange = { changed ->
            val change =
                if (changed.isCustom == settings.isCustomBrightness) {
                    ColorSettingChange.Brightness(changed.value)
                } else {
                    ColorSettingChange.CustomBrightnessEnabled(changed.isCustom)
                }

            onEvent(MangaReaderEvent.ColorSettingChanged(change))
        },
    )
}

// As in J2K, the sheet shows the settings of the viewer in use.
@Composable
private fun ViewerRows(
    mode: ReadingMode,
    orientation: ReaderOrientation?,
    settings: MangaReaderSettings,
    onEvent: (MangaReaderEvent) -> Unit,
) {
    val onImageChange = { change: ImageSettingChange -> onEvent(MangaReaderEvent.ImageSettingChanged(change)) }
    val onDisplayChange = { change: DisplaySettingChange -> onEvent(MangaReaderEvent.DisplaySettingChanged(change)) }
    val rotation = @Composable { RotationRow(orientation = orientation, onEvent = onEvent) }

    if (mode.isPaged) {
        PagedImageRows(settings = settings, onChange = onImageChange)
        rotation()
        TachiGroupTitle(title = stringResource(R.string.manga_reader_pages))
        PagedMoreRows(settings = settings, onImageChange = onImageChange, onDisplayChange = onDisplayChange)
    } else {
        WebtoonImageRows(
            settings = settings,
            hasGaps = mode == ReadingMode.CONTINUOUS_VERTICAL,
            onChange = onImageChange,
        )
        rotation()
        TachiGroupTitle(title = stringResource(R.string.manga_reader_mode_webtoon))
        WebtoonMoreRows(settings = settings, onChange = onImageChange)
    }

    PageTransitionRow(settings = settings, onChange = onDisplayChange)
}

@Composable
private fun RotationRow(
    orientation: ReaderOrientation?,
    onEvent: (MangaReaderEvent) -> Unit,
) {
    val default = stringResource(SharedR.string.reader_default)

    ReaderChoiceRow(
        label = stringResource(SharedR.string.reader_rotation),
        options = listOf(null) + ReaderOrientation.entries,
        selected = orientation,
        optionLabel = { option -> option?.let { stringResource(it.labelRes()) } ?: default },
        onSelect = { option -> onEvent(MangaReaderEvent.OrientationSelected(option)) },
    )
}
