package eu.kanade.tachiyomi.feature.reader.manga.overlays

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.feature.reader.manga.R
import eu.kanade.tachiyomi.feature.reader.manga.components.labelRes
import eu.kanade.tachiyomi.feature.reader.manga.state.CutoutBehavior
import eu.kanade.tachiyomi.feature.reader.manga.state.DisplaySettingChange
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderSettings
import eu.kanade.tachiyomi.feature.reader.manga.state.PageScale
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderBackground
import eu.kanade.tachiyomi.feature.reader.manga.state.ReadingMode

// J2K's order of the backgrounds, and its slider of the vertical bar's height.
private val BACKGROUNDS =
    listOf(
        ReaderBackground.WHITE,
        ReaderBackground.GRAY,
        ReaderBackground.BLACK,
        ReaderBackground.SMART_PAGE,
        ReaderBackground.SMART_THEME,
    )
private val SEEKBAR_HEIGHT_RANGE = 60..100
private const val SEEKBAR_HEIGHT_STEP = 5

/** J2K's general tab: the background, the page number, the screen, the transition page and the vertical seekbar. */
@Composable
internal fun GeneralSettings(
    settings: MangaReaderSettings,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val onChange = { change: DisplaySettingChange -> onEvent(MangaReaderEvent.DisplaySettingChanged(change)) }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.small)) {
        SheetHeading(text = stringResource(R.string.manga_reader_general), isTitle = true)
        SheetHeading(text = stringResource(R.string.manga_reader_background))
        Column(modifier = Modifier.selectableGroup()) {
            BACKGROUNDS.forEach { option ->
                OptionRow(
                    label = stringResource(option.nameRes()),
                    isSelected = option == settings.background,
                    onClick = { onChange(DisplaySettingChange.Background(option)) },
                )
            }
        }

        SwitchRow(
            label = stringResource(R.string.manga_reader_show_page_number),
            isChecked = settings.isPageNumberShown,
            onCheckedChange = { isChecked -> onChange(DisplaySettingChange.PageNumber(isChecked)) },
        )
        SwitchRow(
            label = stringResource(R.string.manga_reader_fullscreen),
            isChecked = settings.isFullscreen,
            onCheckedChange = { isChecked -> onChange(DisplaySettingChange.Fullscreen(isChecked)) },
        )
        SwitchRow(
            label = stringResource(R.string.manga_reader_keep_screen_on),
            isChecked = settings.isKeepScreenOn,
            onCheckedChange = { isChecked -> onChange(DisplaySettingChange.KeepScreenOn(isChecked)) },
        )
        SwitchRow(
            label = stringResource(R.string.manga_reader_always_show_transition),
            isChecked = settings.isTransitionAlwaysShown,
            onCheckedChange = { isChecked -> onChange(DisplaySettingChange.TransitionAlwaysShown(isChecked)) },
        )
        SeekbarSettings(settings = settings, onChange = onChange)
    }
}

@Composable
private fun SeekbarSettings(
    settings: MangaReaderSettings,
    onChange: (DisplaySettingChange) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val percent = stringResource(R.string.manga_reader_percent)

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.small)) {
        SheetHeading(text = stringResource(R.string.manga_reader_vertical_seekbar))
        FlowRow(
            modifier = Modifier.padding(horizontal = LocalTachiSpacing.current.large),
            horizontalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.small),
        ) {
            ReadingMode.entries.forEach { mode ->
                val isVertical = mode in settings.verticalSeekbarModes

                FilterChip(
                    selected = isVertical,
                    onClick = { onChange(DisplaySettingChange.SeekbarMode(mode, !isVertical)) },
                    label = { Text(text = stringResource(mode.labelRes())) },
                )
            }
        }

        SheetHeading(text = stringResource(R.string.manga_reader_vertical_seekbar_height))
        ValueSlider(
            spec =
                SliderSpec(
                    label = stringResource(R.string.manga_reader_vertical_seekbar_height),
                    range = SEEKBAR_HEIGHT_RANGE,
                    step = SEEKBAR_HEIGHT_STEP,
                    valueLabel = { value -> String.format(locale, percent, value) },
                ),
            value = settings.verticalSeekbarHeightPercent,
            isEnabled = true,
            onValueChange = { value -> onChange(DisplaySettingChange.SeekbarHeight(value)) },
        )
        SwitchRow(
            label = stringResource(R.string.manga_reader_vertical_seekbar_left),
            isChecked = settings.isVerticalSeekbarDockedLeft,
            onCheckedChange = { isChecked -> onChange(DisplaySettingChange.SeekbarDockedLeft(isChecked)) },
        )
    }
}

/** The rows of J2K's paged and long strip tabs about how the viewer in use moves and fits the screen. */
@Composable
internal fun ViewerDisplaySettings(
    viewerFlags: Int,
    settings: MangaReaderSettings,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val onChange = { change: DisplaySettingChange -> onEvent(MangaReaderEvent.DisplaySettingChanged(change)) }
    val isPaged = ReadingMode.resolve(viewerFlags = viewerFlags, defaultMode = settings.defaultReadingMode).isPaged

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.small)) {
        SwitchRow(
            label = stringResource(R.string.manga_reader_page_transitions),
            isChecked = settings.isPageTransitionAnimated,
            onCheckedChange = { isChecked -> onChange(DisplaySettingChange.PageTransitions(isChecked)) },
        )

        if (isPaged) PagedDisplaySettings(settings = settings, onChange = onChange)
    }
}

@Composable
private fun PagedDisplaySettings(
    settings: MangaReaderSettings,
    onChange: (DisplaySettingChange) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.small)) {
        SwitchRow(
            label = stringResource(R.string.manga_reader_navigate_pan),
            isChecked = settings.isPanNavigated,
            onCheckedChange = { isChecked -> onChange(DisplaySettingChange.PanNavigation(isChecked)) },
        )

        // J2K offers it only where a wide page is shown whole.
        if (settings.pageScale == PageScale.FIT_SCREEN) {
            SwitchRow(
                label = stringResource(R.string.manga_reader_landscape_zoom),
                isChecked = settings.isLandscapeZoomed,
                onCheckedChange = { isChecked -> onChange(DisplaySettingChange.LandscapeZoomed(isChecked)) },
            )
        }

        // The cutout only matters while the system bars are hidden.
        if (settings.isFullscreen) CutoutSettings(settings = settings, onChange = onChange)
    }
}

@Composable
private fun CutoutSettings(
    settings: MangaReaderSettings,
    onChange: (DisplaySettingChange) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        SheetHeading(text = stringResource(R.string.manga_reader_cutout))
        Column(modifier = Modifier.selectableGroup()) {
            CutoutBehavior.entries.forEach { option ->
                OptionRow(
                    label = stringResource(option.nameRes()),
                    isSelected = option == settings.cutoutBehavior,
                    onClick = { onChange(DisplaySettingChange.Cutout(option)) },
                )
            }
        }

        SheetHeading(text = stringResource(R.string.manga_reader_cutout_landscape))
        // J2K has no "start past" on its side: the stored index 1 means ignore there.
        Column(modifier = Modifier.selectableGroup()) {
            OptionRow(
                label = stringResource(R.string.manga_reader_cutout_pad),
                isSelected = settings.landscapeCutoutBehavior == CutoutBehavior.PAD,
                onClick = { onChange(DisplaySettingChange.LandscapeCutout(CutoutBehavior.PAD)) },
            )
            OptionRow(
                label = stringResource(R.string.manga_reader_cutout_ignore),
                isSelected = settings.landscapeCutoutBehavior != CutoutBehavior.PAD,
                onClick = { onChange(DisplaySettingChange.LandscapeCutout(CutoutBehavior.START_EXTENDED)) },
            )
        }
    }
}

@StringRes
private fun CutoutBehavior.nameRes(): Int =
    when (this) {
        CutoutBehavior.PAD -> R.string.manga_reader_cutout_pad
        CutoutBehavior.START_EXTENDED -> R.string.manga_reader_cutout_start_past
        CutoutBehavior.IGNORE -> R.string.manga_reader_cutout_ignore
    }

@StringRes
private fun ReaderBackground.nameRes(): Int =
    when (this) {
        ReaderBackground.WHITE -> R.string.manga_reader_background_white

        ReaderBackground.GRAY -> R.string.manga_reader_background_gray

        ReaderBackground.BLACK -> R.string.manga_reader_background_black

        ReaderBackground.SMART_PAGE -> R.string.manga_reader_background_smart_page

        // The theme's own background is not one of J2K's choices; it reads as the smart one over the theme.
        ReaderBackground.THEME, ReaderBackground.SMART_THEME -> R.string.manga_reader_background_smart_theme
    }
