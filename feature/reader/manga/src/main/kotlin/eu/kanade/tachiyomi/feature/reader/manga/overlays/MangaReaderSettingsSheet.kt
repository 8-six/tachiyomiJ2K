package eu.kanade.tachiyomi.feature.reader.manga.overlays

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.feature.reader.manga.R
import eu.kanade.tachiyomi.feature.reader.manga.components.labelRes
import eu.kanade.tachiyomi.feature.reader.manga.state.ImageSettingChange
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderSettings
import eu.kanade.tachiyomi.feature.reader.manga.state.PageLayout
import eu.kanade.tachiyomi.feature.reader.manga.state.PageScale
import eu.kanade.tachiyomi.feature.reader.manga.state.ReadingMode
import eu.kanade.tachiyomi.feature.reader.manga.state.ZoomStart
import eu.kanade.tachiyomi.feature.reader.shared.ReaderOrientation
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderChoiceChips
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSettingsPanel
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSettingsSheet
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSheetHeading
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSwitchRow
import eu.kanade.tachiyomi.feature.reader.shared.labelRes
import eu.kanade.tachiyomi.feature.reader.shared.lut.CubeLutProblem
import eu.kanade.tachiyomi.feature.reader.shared.R as SharedR

/** J2K's three tabs: the general choices, the settings of the viewer in use and the filter. */
@Composable
internal fun MangaReaderSettingsSheet(
    viewerFlags: Int,
    settings: MangaReaderSettings,
    lutProblem: CubeLutProblem?,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isPaged = ReadingMode.resolve(viewerFlags = viewerFlags, defaultMode = settings.defaultReadingMode).isPaged
    val viewerTitle = if (isPaged) R.string.manga_reader_paged else R.string.manga_reader_mode_webtoon

    ReaderSettingsSheet(
        onDismiss = { onEvent(MangaReaderEvent.SettingsSheetVisibilityChanged(isVisible = false)) },
        modifier = modifier,
    ) {
        ReaderSettingsPanel(
            tabs =
                listOf(
                    stringResource(SharedR.string.reader_general),
                    stringResource(viewerTitle),
                    stringResource(R.string.manga_reader_filter),
                ),
            onOpenSettings = {
                onEvent(MangaReaderEvent.SettingsSheetVisibilityChanged(isVisible = false))
                onEvent(MangaReaderEvent.ReaderSettingsClicked)
            },
        ) { tab ->
            when (tab) {
                0 -> {
                    GeneralTab(viewerFlags = viewerFlags, settings = settings, onEvent = onEvent)
                }

                1 -> {
                    ImageSettings(viewerFlags = viewerFlags, settings = settings, onEvent = onEvent)
                    ViewerDisplaySettings(viewerFlags = viewerFlags, settings = settings, onEvent = onEvent)
                }

                else -> {
                    ReaderFilterSettings(
                        settings = settings,
                        lutProblem = lutProblem,
                        onChange = { change -> onEvent(MangaReaderEvent.ColorSettingChanged(change)) },
                        onLutFilePick = { uri -> onEvent(MangaReaderEvent.LutFileChosen(uri)) },
                    )
                }
            }
        }
    }
}

// The work's own reading mode and rotation, then what holds for every work.
@Composable
private fun GeneralTab(
    viewerFlags: Int,
    settings: MangaReaderSettings,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        SeriesChoices(viewerFlags = viewerFlags, onEvent = onEvent)
        GeneralSettings(settings = settings, onEvent = onEvent)
        ReaderAutomationSettings(settings = settings, onChange = { change ->
            onEvent(MangaReaderEvent.AutomationSettingChanged(change))
        })
    }
}

@Composable
private fun SeriesChoices(
    viewerFlags: Int,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val mode = ReadingMode.fromFlag(viewerFlags)
    val orientation = ReaderOrientation.fromFlag(viewerFlags)
    val defaultLabel = stringResource(SharedR.string.reader_default)

    Column(modifier = modifier) {
        ReaderSheetHeading(text = stringResource(SharedR.string.reader_for_this_series), isTitle = true)
        ReaderSheetHeading(text = stringResource(SharedR.string.reader_reading_mode))
        ReaderChoiceChips(
            options = listOf(null) + ReadingMode.entries,
            selected = mode,
            label = { option -> option?.let { stringResource(it.labelRes()) } ?: defaultLabel },
            onSelect = { option -> onEvent(MangaReaderEvent.ReadingModeSelected(option)) },
        )
        ReaderSheetHeading(text = stringResource(SharedR.string.reader_rotation))
        ReaderChoiceChips(
            options = listOf(null) + ReaderOrientation.entries,
            selected = orientation,
            label = { option -> option?.let { stringResource(it.labelRes()) } ?: defaultLabel },
            onSelect = { option -> onEvent(MangaReaderEvent.OrientationSelected(option)) },
        )
    }
}

// As in J2K, the sheet shows the image settings of the viewer in use.
@Composable
private fun ImageSettings(
    viewerFlags: Int,
    settings: MangaReaderSettings,
    onEvent: (MangaReaderEvent) -> Unit,
) {
    val shownMode = ReadingMode.resolve(viewerFlags = viewerFlags, defaultMode = settings.defaultReadingMode)
    val onImageChange = { change: ImageSettingChange -> onEvent(MangaReaderEvent.ImageSettingChanged(change)) }

    if (shownMode.isPaged) {
        PagedImageSettings(settings = settings, onChange = onImageChange)
    } else {
        WebtoonImageSettings(
            settings = settings,
            hasGaps = shownMode == ReadingMode.CONTINUOUS_VERTICAL,
            onChange = onImageChange,
        )
    }
}

@Composable
private fun PagedImageSettings(
    settings: MangaReaderSettings,
    onChange: (ImageSettingChange) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        ReaderSheetHeading(text = stringResource(R.string.manga_reader_page_layout))
        ReaderChoiceChips(
            options = PageLayout.entries,
            selected = settings.pageLayout,
            label = { option -> stringResource(option.labelRes()) },
            onSelect = { option -> onChange(ImageSettingChange.Layout(option)) },
        )

        ReaderSwitchRow(
            label = stringResource(R.string.manga_reader_invert_double_pages),
            isChecked = settings.isDoublePageInverted,
            onCheckedChange = { isChecked -> onChange(ImageSettingChange.DoublePagesInverted(isChecked)) },
        )
        ReaderSwitchRow(
            label = stringResource(R.string.manga_reader_split_wide_pages),
            isChecked = settings.isWidePageSplit,
            onCheckedChange = { isChecked -> onChange(ImageSettingChange.WidePagesSplit(isChecked)) },
        )
        ReaderSwitchRow(
            label = stringResource(R.string.manga_reader_crop_borders),
            isChecked = settings.isBorderCropped,
            onCheckedChange = { isChecked -> onChange(ImageSettingChange.BordersCropped(isChecked)) },
        )
        ReaderSheetHeading(text = stringResource(R.string.manga_reader_scale_type))
        ReaderChoiceChips(
            options = PageScale.entries,
            selected = settings.pageScale,
            label = { option -> stringResource(option.labelRes()) },
            onSelect = { option -> onChange(ImageSettingChange.Scale(option)) },
        )

        ReaderSheetHeading(text = stringResource(R.string.manga_reader_zoom_start))
        ReaderChoiceChips(
            options = ZoomStart.entries,
            selected = settings.zoomStart,
            label = { option -> stringResource(option.labelRes()) },
            onSelect = { option -> onChange(ImageSettingChange.Start(option)) },
        )
    }
}
