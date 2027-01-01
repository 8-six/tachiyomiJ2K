package eu.kanade.tachiyomi.feature.reader.manga.overlays

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiOptionalRows
import eu.kanade.tachiyomi.feature.reader.manga.R
import eu.kanade.tachiyomi.feature.reader.manga.components.labelRes
import eu.kanade.tachiyomi.feature.reader.manga.state.DisplaySettingChange
import eu.kanade.tachiyomi.feature.reader.manga.state.ImageSettingChange
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderSettings
import eu.kanade.tachiyomi.feature.reader.manga.state.PageLayout
import eu.kanade.tachiyomi.feature.reader.manga.state.PageScale
import eu.kanade.tachiyomi.feature.reader.manga.state.ZoomStart
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderChoiceRow
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSwitchRow

/** The settings of the paged viewer the sheet opens with. */
@Composable
internal fun PagedImageRows(
    settings: MangaReaderSettings,
    onChange: (ImageSettingChange) -> Unit,
) {
    ReaderSwitchRow(
        label = stringResource(R.string.manga_reader_crop_borders),
        isChecked = settings.isBorderCropped,
        onCheckedChange = { isChecked -> onChange(ImageSettingChange.BordersCropped(isChecked)) },
    )
    ReaderChoiceRow(
        label = stringResource(R.string.manga_reader_page_layout),
        options = PageLayout.entries,
        selected = settings.pageLayout,
        optionLabel = { option -> stringResource(option.labelRes()) },
        onSelect = { option -> onChange(ImageSettingChange.Layout(option)) },
    )
    ReaderChoiceRow(
        label = stringResource(R.string.manga_reader_scale_type),
        options = PageScale.entries,
        selected = settings.pageScale,
        optionLabel = { option -> stringResource(option.labelRes()) },
        onSelect = { option -> onChange(ImageSettingChange.Scale(option)) },
    )
}

/** The rest of the paged viewer's settings. */
@Composable
internal fun PagedMoreRows(
    settings: MangaReaderSettings,
    onImageChange: (ImageSettingChange) -> Unit,
    onDisplayChange: (DisplaySettingChange) -> Unit,
) {
    ReaderChoiceRow(
        label = stringResource(R.string.manga_reader_zoom_start),
        options = ZoomStart.entries,
        selected = settings.zoomStart,
        optionLabel = { option -> stringResource(option.labelRes()) },
        onSelect = { option -> onImageChange(ImageSettingChange.Start(option)) },
    )

    // J2K offers it only where a wide page is shown whole.
    TachiOptionalRows(isVisible = settings.pageScale == PageScale.FIT_SCREEN) {
        ReaderSwitchRow(
            label = stringResource(R.string.manga_reader_landscape_zoom),
            isChecked = settings.isLandscapeZoomed,
            onCheckedChange = { isChecked -> onDisplayChange(DisplaySettingChange.LandscapeZoomed(isChecked)) },
        )
    }

    ReaderSwitchRow(
        label = stringResource(R.string.manga_reader_split_wide_pages),
        isChecked = settings.isWidePageSplit,
        onCheckedChange = { isChecked -> onImageChange(ImageSettingChange.WidePagesSplit(isChecked)) },
    )
    ReaderSwitchRow(
        label = stringResource(R.string.manga_reader_invert_double_pages),
        isChecked = settings.isDoublePageInverted,
        onCheckedChange = { isChecked -> onImageChange(ImageSettingChange.DoublePagesInverted(isChecked)) },
    )
    ReaderSwitchRow(
        label = stringResource(R.string.manga_reader_navigate_pan),
        isChecked = settings.isPanNavigated,
        onCheckedChange = { isChecked -> onDisplayChange(DisplaySettingChange.PanNavigation(isChecked)) },
    )
}
