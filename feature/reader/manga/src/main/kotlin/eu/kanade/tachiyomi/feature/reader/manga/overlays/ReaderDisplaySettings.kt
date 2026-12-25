package eu.kanade.tachiyomi.feature.reader.manga.overlays

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiFilterChip
import eu.kanade.tachiyomi.feature.reader.manga.R
import eu.kanade.tachiyomi.feature.reader.manga.components.labelRes
import eu.kanade.tachiyomi.feature.reader.manga.state.CutoutBehavior
import eu.kanade.tachiyomi.feature.reader.manga.state.DisplaySettingChange
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderSettings
import eu.kanade.tachiyomi.feature.reader.manga.state.PageScale
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderBackground
import eu.kanade.tachiyomi.feature.reader.manga.state.ReadingMode
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderChipRow
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderChoiceChips
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSheetHeading
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSlider
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSliderSpec
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSwitchRow
import eu.kanade.tachiyomi.feature.reader.shared.R as SharedR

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

    Column(modifier = modifier) {
        ReaderSheetHeading(text = stringResource(SharedR.string.reader_display), isTitle = true)
        ReaderSheetHeading(text = stringResource(R.string.manga_reader_background))
        ReaderChoiceChips(
            options = BACKGROUNDS,
            selected = settings.background,
            label = { option -> stringResource(option.nameRes()) },
            onSelect = { option -> onChange(DisplaySettingChange.Background(option)) },
        )

        ReaderSwitchRow(
            label = stringResource(SharedR.string.reader_fullscreen),
            isChecked = settings.isFullscreen,
            onCheckedChange = { isChecked -> onChange(DisplaySettingChange.Fullscreen(isChecked)) },
        )
        ReaderSwitchRow(
            label = stringResource(SharedR.string.reader_keep_screen_on),
            isChecked = settings.isKeepScreenOn,
            onCheckedChange = { isChecked -> onChange(DisplaySettingChange.KeepScreenOn(isChecked)) },
        )
        ReaderSwitchRow(
            label = stringResource(SharedR.string.reader_show_page_number),
            isChecked = settings.isPageNumberShown,
            onCheckedChange = { isChecked -> onChange(DisplaySettingChange.PageNumber(isChecked)) },
        )
        ReaderSwitchRow(
            label = stringResource(SharedR.string.reader_always_show_transition),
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

    Column(modifier = modifier) {
        ReaderSheetHeading(text = stringResource(R.string.manga_reader_vertical_seekbar))
        ReaderChipRow {
            ReadingMode.entries.forEach { mode ->
                val isVertical = mode in settings.verticalSeekbarModes

                TachiFilterChip(
                    label = stringResource(mode.labelRes()),
                    selected = isVertical,
                    onClick = { onChange(DisplaySettingChange.SeekbarMode(mode, !isVertical)) },
                )
            }
        }

        ReaderSlider(
            spec =
                ReaderSliderSpec(
                    label = stringResource(R.string.manga_reader_vertical_seekbar_height),
                    range = SEEKBAR_HEIGHT_RANGE,
                    step = SEEKBAR_HEIGHT_STEP,
                    valueText = String.format(locale, percent, settings.verticalSeekbarHeightPercent),
                ),
            value = settings.verticalSeekbarHeightPercent,
            onValueChange = { value -> onChange(DisplaySettingChange.SeekbarHeight(value)) },
        )
        ReaderSwitchRow(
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

    Column(modifier = modifier) {
        ReaderSwitchRow(
            label = stringResource(SharedR.string.reader_page_transitions),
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
    Column(modifier = modifier) {
        ReaderSwitchRow(
            label = stringResource(R.string.manga_reader_navigate_pan),
            isChecked = settings.isPanNavigated,
            onCheckedChange = { isChecked -> onChange(DisplaySettingChange.PanNavigation(isChecked)) },
        )

        // J2K offers it only where a wide page is shown whole.
        if (settings.pageScale == PageScale.FIT_SCREEN) {
            ReaderSwitchRow(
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
        ReaderSheetHeading(text = stringResource(R.string.manga_reader_cutout))
        ReaderChoiceChips(
            options = CutoutBehavior.entries,
            selected = settings.cutoutBehavior,
            label = { option -> stringResource(option.nameRes()) },
            onSelect = { option -> onChange(DisplaySettingChange.Cutout(option)) },
        )

        ReaderSheetHeading(text = stringResource(R.string.manga_reader_cutout_landscape))
        // J2K has no "start past" on its side: the stored index 1 means ignore there.
        ReaderChoiceChips(
            options = listOf(CutoutBehavior.PAD, CutoutBehavior.IGNORE),
            selected =
                if (settings.landscapeCutoutBehavior ==
                    CutoutBehavior.PAD
                ) {
                    CutoutBehavior.PAD
                } else {
                    CutoutBehavior.IGNORE
                },
            label = { option -> stringResource(option.nameRes()) },
            onSelect = { option ->
                val stored = if (option == CutoutBehavior.PAD) option else CutoutBehavior.START_EXTENDED

                onChange(DisplaySettingChange.LandscapeCutout(stored))
            },
        )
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
