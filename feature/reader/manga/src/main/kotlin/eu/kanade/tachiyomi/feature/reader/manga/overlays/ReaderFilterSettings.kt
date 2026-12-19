package eu.kanade.tachiyomi.feature.reader.manga.overlays

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.feature.reader.manga.R
import eu.kanade.tachiyomi.feature.reader.manga.components.isHdrSupported
import eu.kanade.tachiyomi.feature.reader.manga.components.isPageShaderSupported
import eu.kanade.tachiyomi.feature.reader.manga.components.labelRes
import eu.kanade.tachiyomi.feature.reader.manga.state.CUSTOM_BRIGHTNESS_RANGE
import eu.kanade.tachiyomi.feature.reader.manga.state.ColorFilterMode
import eu.kanade.tachiyomi.feature.reader.manga.state.ColorPreset
import eu.kanade.tachiyomi.feature.reader.manga.state.ColorSettingChange
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderSettings
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderColorMatrix
import eu.kanade.tachiyomi.feature.reader.manga.state.SHARPEN_RANGE
import eu.kanade.tachiyomi.feature.reader.manga.state.channel
import eu.kanade.tachiyomi.feature.reader.manga.state.withChannel
import eu.kanade.tachiyomi.feature.reader.shared.lut.CubeLutProblem
import eu.kanade.tachiyomi.feature.reader.shared.lut.reasonRes
import kotlin.math.roundToInt
import eu.kanade.tachiyomi.feature.reader.shared.R as SharedR

const val MANGA_READER_BRIGHTNESS_SLIDER_TAG = "manga_reader_brightness_slider"
const val MANGA_READER_CONTRAST_SLIDER_TAG = "manga_reader_contrast_slider"
const val MANGA_READER_SHARPEN_SLIDER_TAG = "manga_reader_sharpen_slider"
const val MANGA_READER_LUT_FILE_TAG = "manga_reader_lut_file"
const val MANGA_READER_LUT_PROBLEM_TAG = "manga_reader_lut_problem"

// J2K's sharpening slider moves in steps of 5.
private const val SHARPEN_STEP = 5

// .cube files have no registered MIME type, so the picker offers every file, as in J2K.
private const val ANY_FILE = "*/*"

private const val CHANNEL_MAX = 255
private val CHANNEL_RANGE = 0..CHANNEL_MAX

/**
 * J2K's filter tab: custom brightness, the colour filter with its blend mode, grayscale, inverted colours, the colour
 * preset and contrast, then sharpening and the colour LUT where the GPU shader runs, and HDR pages.
 */
@Composable
internal fun ReaderFilterSettings(
    settings: MangaReaderSettings,
    lutProblem: CubeLutProblem?,
    onChange: (ColorSettingChange) -> Unit,
    onLutFilePick: (uri: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.small)) {
        SheetHeading(text = stringResource(R.string.manga_reader_filter), isTitle = true)
        SwitchRow(
            label = stringResource(R.string.manga_reader_custom_brightness),
            isChecked = settings.isCustomBrightness,
            onCheckedChange = { isChecked -> onChange(ColorSettingChange.CustomBrightnessEnabled(isChecked)) },
        )
        ValueSlider(
            spec =
                SliderSpec(
                    label = stringResource(R.string.manga_reader_brightness),
                    range = CUSTOM_BRIGHTNESS_RANGE,
                ),
            value = settings.customBrightness,
            isEnabled = settings.isCustomBrightness,
            onValueChange = { value -> onChange(ColorSettingChange.Brightness(value)) },
            modifier = Modifier.testTag(MANGA_READER_BRIGHTNESS_SLIDER_TAG),
        )
        SwitchRow(
            label = stringResource(R.string.manga_reader_custom_color_filter),
            isChecked = settings.isColorFilterEnabled,
            onCheckedChange = { isChecked -> onChange(ColorSettingChange.ColorFilterEnabled(isChecked)) },
        )
        ColorFilterControls(settings = settings, onChange = onChange)
        SwitchRow(
            label = stringResource(R.string.manga_reader_grayscale),
            isChecked = settings.isGrayscale,
            onCheckedChange = { isChecked -> onChange(ColorSettingChange.Grayscale(isChecked)) },
        )
        SwitchRow(
            label = stringResource(R.string.manga_reader_inverted_colors),
            isChecked = settings.isColorInverted,
            onCheckedChange = { isChecked -> onChange(ColorSettingChange.InvertedColors(isChecked)) },
        )
        PresetAndContrast(settings = settings, onChange = onChange)

        if (isPageShaderSupported) {
            ShaderControls(
                settings = settings,
                lutProblem = lutProblem,
                onChange = onChange,
                onLutFilePick = onLutFilePick,
            )
        }

        if (isHdrSupported()) {
            SwitchRow(
                label = stringResource(R.string.manga_reader_hdr_pages),
                isChecked = settings.isHdr,
                onCheckedChange = { isChecked -> onChange(ColorSettingChange.Hdr(isChecked)) },
            )
        }
    }
}

@Composable
private fun PresetAndContrast(
    settings: MangaReaderSettings,
    onChange: (ColorSettingChange) -> Unit,
) = SettingsGroup {
    SheetHeading(text = stringResource(R.string.manga_reader_color_preset))
    Column(modifier = Modifier.selectableGroup()) {
        ColorPreset.entries.forEach { preset ->
            OptionRow(
                label = stringResource(preset.labelRes()),
                isSelected = preset == settings.colorPreset,
                onClick = { onChange(ColorSettingChange.Preset(preset)) },
            )
        }
    }

    SheetHeading(text = stringResource(R.string.manga_reader_contrast))
    ValueSlider(
        spec =
            SliderSpec(
                label = stringResource(R.string.manga_reader_contrast),
                range = ReaderColorMatrix.CONTRAST_RANGE,
            ),
        value = settings.contrast,
        isEnabled = true,
        onValueChange = { value -> onChange(ColorSettingChange.Contrast(value)) },
        modifier = Modifier.testTag(MANGA_READER_CONTRAST_SLIDER_TAG),
    )
}

// Sharpening and the LUT run in the page shader, so they show only where it does (API 33+).
@Composable
private fun ShaderControls(
    settings: MangaReaderSettings,
    lutProblem: CubeLutProblem?,
    onChange: (ColorSettingChange) -> Unit,
    onLutFilePick: (uri: String) -> Unit,
) = SettingsGroup {
    SheetHeading(text = stringResource(R.string.manga_reader_sharpen))
    ValueSlider(
        spec =
            SliderSpec(
                label = stringResource(R.string.manga_reader_sharpen),
                range = SHARPEN_RANGE,
                step = SHARPEN_STEP,
            ),
        value = settings.sharpen,
        isEnabled = true,
        onValueChange = { value -> onChange(ColorSettingChange.Sharpen(value)) },
        modifier = Modifier.testTag(MANGA_READER_SHARPEN_SLIDER_TAG),
    )
    LutControls(
        settings = settings,
        problem = lutProblem,
        onChange = onChange,
        onFilePick = onLutFilePick,
    )
}

// J2K shows the switch once a file was chosen; the file row picks a new one, which turns the LUT on.
@Composable
private fun LutControls(
    settings: MangaReaderSettings,
    problem: CubeLutProblem?,
    onChange: (ColorSettingChange) -> Unit,
    onFilePick: (uri: String) -> Unit,
) = SettingsGroup {
    val currentOnFilePick by rememberUpdatedState(onFilePick)
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let { chosen -> currentOnFilePick(chosen.toString()) }
        }

    if (settings.lutName.isNotBlank()) {
        SwitchRow(
            label = stringResource(R.string.manga_reader_color_lut_named, settings.lutName),
            isChecked = settings.isLutEnabled,
            onCheckedChange = { isChecked -> onChange(ColorSettingChange.LutEnabled(isChecked)) },
        )
    }

    ActionRow(
        title = stringResource(R.string.manga_reader_color_lut_file),
        summary = settings.lutName.ifBlank { stringResource(R.string.manga_reader_color_lut_none) },
        onClick = { picker.launch(arrayOf(ANY_FILE)) },
        modifier = Modifier.testTag(MANGA_READER_LUT_FILE_TAG),
    )

    problem?.let { found ->
        Text(
            text = stringResource(SharedR.string.reader_color_lut_invalid, stringResource(found.reasonRes())),
            modifier =
                Modifier
                    .padding(horizontal = LocalTachiSpacing.current.large)
                    .semantics { liveRegion = LiveRegionMode.Polite }
                    .testTag(MANGA_READER_LUT_PROBLEM_TAG),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun ActionRow(
    title: String,
    summary: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .sizeIn(minHeight = TachiTokens.TouchTarget)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = spacing.large, vertical = spacing.small),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text = title, style = MaterialTheme.typography.bodyLarge)
        Text(
            text = summary,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun ColorFilterControls(
    settings: MangaReaderSettings,
    onChange: (ColorSettingChange) -> Unit,
) {
    val color = settings.colorFilterValue
    val isAlphaSet = color.channel(FilterChannel.ALPHA.shift) > 0

    FilterChannel.entries.forEach { channel ->
        ValueSlider(
            spec =
                SliderSpec(
                    label = stringResource(channel.nameRes),
                    range = CHANNEL_RANGE,
                    initial = stringResource(channel.initialRes),
                ),
            value = color.channel(channel.shift),
            // As in J2K, the colour channels wait for an opacity above 0.
            isEnabled = settings.isColorFilterEnabled && (channel == FilterChannel.ALPHA || isAlphaSet),
            onValueChange = { value ->
                onChange(ColorSettingChange.FilterColor(color.withChannel(shift = channel.shift, value = value)))
            },
        )
    }

    SheetHeading(text = stringResource(R.string.manga_reader_color_filter_blend_mode))
    Column(modifier = Modifier.selectableGroup()) {
        ColorFilterMode.entries.forEach { option ->
            OptionRow(
                label = stringResource(option.labelRes()),
                isSelected = option == settings.colorFilterMode,
                onClick = { onChange(ColorSettingChange.FilterMode(option)) },
            )
        }
    }
}

@Composable
internal fun ValueSlider(
    spec: SliderSpec,
    value: Int,
    isEnabled: Boolean,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val range = spec.range
    val spacing = LocalTachiSpacing.current
    val currentValue by rememberUpdatedState(value)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val steps = spec.step.takeIf { step -> step > 1 }?.let { step -> (range.last - range.first) / step - 1 } ?: 0
    val slider =
        remember(range, steps) { SliderState(value.toFloat(), steps, range.first.toFloat()..range.last.toFloat()) }

    LaunchedEffect(slider) {
        snapshotFlow { currentValue }.collect { stored -> slider.value = stored.toFloat() }
    }

    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = spacing.large),
        horizontalArrangement = Arrangement.spacedBy(spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        spec.initial?.let { text -> Text(text = text, style = MaterialTheme.typography.labelLarge) }
        Slider(
            state = slider,
            onValueChange = { moved ->
                val rounded = moved.roundToInt()

                slider.value = moved

                if (rounded != currentValue) currentOnValueChange(rounded)
            },
            modifier =
                Modifier
                    .weight(1f)
                    .sizeIn(minHeight = TachiTokens.TouchTarget)
                    .semantics { contentDescription = spec.label },
            enabled = isEnabled,
        )
        Text(
            text = spec.valueLabel(value),
            modifier = Modifier.widthIn(min = ValueWidth),
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.End,
        )
    }
}

private val ValueWidth = 32.dp

/**
 * A slider's accessible name, value range, the step between its stops, the channel initial J2K shows before colour
 * sliders and how the value is written beside it.
 */
internal data class SliderSpec(
    val label: String,
    val range: IntRange,
    val initial: String? = null,
    val step: Int = 1,
    val valueLabel: (Int) -> String = Int::toString,
)

// One column with the sheet's spacing, so a group of rows emits a single layout.
@Composable
private fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.small), content = content)
}
