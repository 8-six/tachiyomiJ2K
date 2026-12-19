package eu.kanade.tachiyomi.feature.reader.manga.overlays

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.feature.reader.manga.R
import eu.kanade.tachiyomi.feature.reader.manga.state.ImageSettingChange
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderSettings

// J2K's slider stops: side padding 0 to 25 % by 5, page gap 0 to 32 dp by 4.
private val SIDE_PADDING_RANGE = 0..25
private const val SIDE_PADDING_STEP = 5
private val PAGE_GAP_RANGE = 0..32
private const val PAGE_GAP_STEP = 4

/**
 * J2K's long strip group of the reader sheet. [hasGaps] is the long strip with gaps, whose crop switch is the paged
 * one, as in J2K.
 */
@Composable
internal fun WebtoonImageSettings(
    settings: MangaReaderSettings,
    hasGaps: Boolean,
    onChange: (ImageSettingChange) -> Unit,
    modifier: Modifier = Modifier,
) {
    val none = stringResource(R.string.manga_reader_none)
    val percent = stringResource(R.string.manga_reader_percent)
    val dp = stringResource(R.string.manga_reader_dp)
    val locale = LocalConfiguration.current.locales[0]

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.small)) {
        SheetHeading(text = stringResource(R.string.manga_reader_mode_webtoon), isTitle = true)
        SwitchRow(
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
        ZoomSwitches(settings = settings, onChange = onChange)
        SwitchRow(
            label = stringResource(R.string.manga_reader_split_wide_pages),
            isChecked = settings.isWebtoonSplit,
            onCheckedChange = { isChecked -> onChange(ImageSettingChange.WebtoonSplit(isChecked)) },
        )
        SwitchRow(
            label = stringResource(R.string.manga_reader_invert_double_pages),
            isChecked = settings.isWebtoonDoublePageInverted,
            onCheckedChange = { isChecked -> onChange(ImageSettingChange.WebtoonDoublePagesInverted(isChecked)) },
        )
        SheetHeading(text = stringResource(R.string.manga_reader_side_padding))
        ValueSlider(
            spec =
                SliderSpec(
                    label = stringResource(R.string.manga_reader_side_padding),
                    range = SIDE_PADDING_RANGE,
                    step = SIDE_PADDING_STEP,
                    valueLabel = { value -> if (value == 0) none else String.format(locale, percent, value) },
                ),
            value = settings.webtoonSidePadding,
            isEnabled = true,
            onValueChange = { value -> onChange(ImageSettingChange.SidePadding(value)) },
        )
        SheetHeading(text = stringResource(R.string.manga_reader_page_gap))
        ValueSlider(
            spec =
                SliderSpec(
                    label = stringResource(R.string.manga_reader_page_gap),
                    range = PAGE_GAP_RANGE,
                    step = PAGE_GAP_STEP,
                    valueLabel = { value -> if (value == 0) none else String.format(locale, dp, value) },
                ),
            value = settings.webtoonPageGap,
            isEnabled = true,
            onValueChange = { value -> onChange(ImageSettingChange.PageGap(value)) },
        )
    }
}

// J2K puts the zoom switches right after the crop switch.
@Composable
private fun ColumnScope.ZoomSwitches(
    settings: MangaReaderSettings,
    onChange: (ImageSettingChange) -> Unit,
) {
    SwitchRow(
        label = stringResource(R.string.manga_reader_enable_zoom_out),
        isChecked = settings.isWebtoonZoomOutEnabled,
        onCheckedChange = { isChecked -> onChange(ImageSettingChange.WebtoonZoomOut(isChecked)) },
    )
    SwitchRow(
        label = stringResource(R.string.manga_reader_disable_pinch_zoom),
        isChecked = settings.isWebtoonPinchZoomDisabled,
        onCheckedChange = { isChecked -> onChange(ImageSettingChange.WebtoonPinchZoomDisabled(isChecked)) },
    )
}
