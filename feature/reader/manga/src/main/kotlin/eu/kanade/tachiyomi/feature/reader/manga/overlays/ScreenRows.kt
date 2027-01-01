package eu.kanade.tachiyomi.feature.reader.manga.overlays

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiOptionalRows
import eu.kanade.tachiyomi.feature.reader.manga.R
import eu.kanade.tachiyomi.feature.reader.manga.state.CutoutBehavior
import eu.kanade.tachiyomi.feature.reader.manga.state.DisplaySettingChange
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderSettings
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderBackground
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderChoiceRow
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSwitchRow
import eu.kanade.tachiyomi.feature.reader.shared.R as SharedR

// J2K's order. The theme's own background is not one of its choices; it reads as the smart one over the theme.
private val BACKGROUNDS =
    listOf(
        ReaderBackground.WHITE,
        ReaderBackground.GRAY,
        ReaderBackground.BLACK,
        ReaderBackground.SMART_PAGE,
        ReaderBackground.SMART_THEME,
    )

/** What surrounds the page: the screen, the page number, the transition page, the background and the cutout. */
@Composable
internal fun ScreenRows(
    settings: MangaReaderSettings,
    isPaged: Boolean,
    onChange: (DisplaySettingChange) -> Unit,
) {
    ReaderSwitchRow(
        label = stringResource(SharedR.string.reader_keep_screen_on),
        isChecked = settings.isKeepScreenOn,
        onCheckedChange = { isChecked -> onChange(DisplaySettingChange.KeepScreenOn(isChecked)) },
    )
    ReaderSwitchRow(
        label = stringResource(SharedR.string.reader_fullscreen),
        isChecked = settings.isFullscreen,
        onCheckedChange = { isChecked -> onChange(DisplaySettingChange.Fullscreen(isChecked)) },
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
    ReaderChoiceRow(
        label = stringResource(R.string.manga_reader_background),
        options = BACKGROUNDS,
        selected = settings.background.takeIf { it in BACKGROUNDS } ?: ReaderBackground.SMART_THEME,
        optionLabel = { option -> stringResource(option.nameRes()) },
        onSelect = { option -> onChange(DisplaySettingChange.Background(option)) },
    )

    // The cutout only matters while the system bars are hidden, and upright only to the paged viewer.
    TachiOptionalRows(isVisible = settings.isFullscreen && isPaged) {
        CutoutRow(settings = settings, onChange = onChange)
    }

    TachiOptionalRows(isVisible = settings.isFullscreen) {
        LandscapeCutoutRow(settings = settings, onChange = onChange)
    }
}

@Composable
private fun CutoutRow(
    settings: MangaReaderSettings,
    onChange: (DisplaySettingChange) -> Unit,
) {
    ReaderChoiceRow(
        label = stringResource(R.string.manga_reader_cutout),
        options = CutoutBehavior.entries,
        selected = settings.cutoutBehavior,
        optionLabel = { option -> stringResource(option.nameRes()) },
        onSelect = { option -> onChange(DisplaySettingChange.Cutout(option)) },
    )
}

@Composable
private fun LandscapeCutoutRow(
    settings: MangaReaderSettings,
    onChange: (DisplaySettingChange) -> Unit,
) {
    // J2K has no "start past" on its side: the stored index 1 means ignore there.
    ReaderChoiceRow(
        label = stringResource(R.string.manga_reader_cutout_landscape),
        options = listOf(CutoutBehavior.PAD, CutoutBehavior.IGNORE),
        selected = settings.landscapeCutoutBehavior.takeIf { it == CutoutBehavior.PAD } ?: CutoutBehavior.IGNORE,
        optionLabel = { option -> stringResource(option.nameRes()) },
        onSelect = { option ->
            val stored = if (option == CutoutBehavior.PAD) option else CutoutBehavior.START_EXTENDED

            onChange(DisplaySettingChange.LandscapeCutout(stored))
        },
    )
}

/** Both viewers read it: the pager for its pages, the long strip for a tap that scrolls. */
@Composable
internal fun PageTransitionRow(
    settings: MangaReaderSettings,
    onChange: (DisplaySettingChange) -> Unit,
) {
    ReaderSwitchRow(
        label = stringResource(SharedR.string.reader_page_transitions),
        isChecked = settings.isPageTransitionAnimated,
        onCheckedChange = { isChecked -> onChange(DisplaySettingChange.PageTransitions(isChecked)) },
    )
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
        ReaderBackground.THEME, ReaderBackground.SMART_THEME -> R.string.manga_reader_background_smart_theme
    }
