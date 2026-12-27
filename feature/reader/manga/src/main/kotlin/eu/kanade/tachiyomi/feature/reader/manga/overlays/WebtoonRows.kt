package eu.kanade.tachiyomi.feature.reader.manga.overlays

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiStepperRow
import eu.kanade.tachiyomi.feature.reader.manga.R
import eu.kanade.tachiyomi.feature.reader.manga.state.ImageSettingChange
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderSettings
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSwitchRow

// J2K's stops: side padding 0 to 25 % by 5, page gap 0 to 32 dp by 4.
private val SIDE_PADDING_RANGE = 0..25
private const val SIDE_PADDING_STEP = 5
private val PAGE_GAP_RANGE = 0..32
private const val PAGE_GAP_STEP = 4

/**
 * The settings of the long strip the sheet opens with. [hasGaps] is the long strip with gaps, whose crop switch is the
 * paged one, as in J2K.
 */
@Composable
internal fun WebtoonImageRows(
    settings: MangaReaderSettings,
    hasGaps: Boolean,
    onChange: (ImageSettingChange) -> Unit,
) {
    ReaderSwitchRow(
        label = stringResource(R.string.manga_reader_crop_borders),
        isChecked = if (hasGaps) settings.isBorderCropped else settings.isWebtoonBorderCropped,
        onCheckedChange = { isChecked ->
            onChange(
                if (hasGaps) {
                    ImageSettingChange.BordersCropped(isChecked)
                } else {
                    ImageSettingChange.WebtoonBordersCropped(isChecked)
                },
            )
        },
    )
    TachiStepperRow(
        label = stringResource(R.string.manga_reader_side_padding),
        value = settings.webtoonSidePadding,
        range = SIDE_PADDING_RANGE,
        valueText = stringResource(R.string.manga_reader_percent, settings.webtoonSidePadding),
        onValueChange = { value -> onChange(ImageSettingChange.SidePadding(value)) },
        step = SIDE_PADDING_STEP,
    )
    TachiStepperRow(
        label = stringResource(R.string.manga_reader_page_gap),
        value = settings.webtoonPageGap,
        range = PAGE_GAP_RANGE,
        valueText = stringResource(R.string.manga_reader_dp, settings.webtoonPageGap),
        onValueChange = { value -> onChange(ImageSettingChange.PageGap(value)) },
        step = PAGE_GAP_STEP,
    )
}

/** The rest of the long strip's settings. */
@Composable
internal fun WebtoonMoreRows(
    settings: MangaReaderSettings,
    onChange: (ImageSettingChange) -> Unit,
) {
    ReaderSwitchRow(
        label = stringResource(R.string.manga_reader_enable_zoom_out),
        isChecked = settings.isWebtoonZoomOutEnabled,
        onCheckedChange = { isChecked -> onChange(ImageSettingChange.WebtoonZoomOut(isChecked)) },
    )
    ReaderSwitchRow(
        label = stringResource(R.string.manga_reader_disable_pinch_zoom),
        isChecked = settings.isWebtoonPinchZoomDisabled,
        onCheckedChange = { isChecked -> onChange(ImageSettingChange.WebtoonPinchZoomDisabled(isChecked)) },
    )
    ReaderSwitchRow(
        label = stringResource(R.string.manga_reader_split_wide_pages),
        isChecked = settings.isWebtoonSplit,
        onCheckedChange = { isChecked -> onChange(ImageSettingChange.WebtoonSplit(isChecked)) },
    )
    ReaderSwitchRow(
        label = stringResource(R.string.manga_reader_invert_double_pages),
        isChecked = settings.isWebtoonDoublePageInverted,
        onCheckedChange = { isChecked -> onChange(ImageSettingChange.WebtoonDoublePagesInverted(isChecked)) },
    )
}
