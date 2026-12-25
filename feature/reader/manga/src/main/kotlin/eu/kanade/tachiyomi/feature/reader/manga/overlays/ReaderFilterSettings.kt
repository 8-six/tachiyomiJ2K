package eu.kanade.tachiyomi.feature.reader.manga.overlays

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.launchPicker
import eu.kanade.tachiyomi.feature.reader.manga.R
import eu.kanade.tachiyomi.feature.reader.manga.components.isHdrSupported
import eu.kanade.tachiyomi.feature.reader.manga.components.isPageShaderSupported
import eu.kanade.tachiyomi.feature.reader.manga.components.labelRes
import eu.kanade.tachiyomi.feature.reader.manga.state.ColorFilterMode
import eu.kanade.tachiyomi.feature.reader.manga.state.ColorPreset
import eu.kanade.tachiyomi.feature.reader.manga.state.ColorSettingChange
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderSettings
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderColorMatrix
import eu.kanade.tachiyomi.feature.reader.manga.state.SHARPEN_RANGE
import eu.kanade.tachiyomi.feature.reader.manga.state.brightness
import eu.kanade.tachiyomi.feature.reader.manga.state.channel
import eu.kanade.tachiyomi.feature.reader.manga.state.withChannel
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderBrightnessSettings
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderChoiceChips
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSheetHeading
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSlider
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSliderSpec
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSwitchRow
import eu.kanade.tachiyomi.feature.reader.shared.lut.CubeLutProblem
import eu.kanade.tachiyomi.feature.reader.shared.lut.reasonRes
import eu.kanade.tachiyomi.feature.reader.shared.R as SharedR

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
    Column(modifier = modifier) {
        ReaderBrightnessSettings(
            brightness = settings.brightness,
            onChange = { changed ->
                onChange(
                    if (changed.isCustom == settings.isCustomBrightness) {
                        ColorSettingChange.Brightness(changed.value)
                    } else {
                        ColorSettingChange.CustomBrightnessEnabled(changed.isCustom)
                    },
                )
            },
        )
        ReaderSwitchRow(
            label = stringResource(R.string.manga_reader_custom_color_filter),
            isChecked = settings.isColorFilterEnabled,
            onCheckedChange = { isChecked -> onChange(ColorSettingChange.ColorFilterEnabled(isChecked)) },
        )
        ColorFilterControls(settings = settings, onChange = onChange)
        ReaderSwitchRow(
            label = stringResource(R.string.manga_reader_grayscale),
            isChecked = settings.isGrayscale,
            onCheckedChange = { isChecked -> onChange(ColorSettingChange.Grayscale(isChecked)) },
        )
        ReaderSwitchRow(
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
            ReaderSwitchRow(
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
    ReaderSheetHeading(text = stringResource(R.string.manga_reader_color_preset))
    ReaderChoiceChips(
        options = ColorPreset.entries,
        selected = settings.colorPreset,
        label = { preset -> stringResource(preset.labelRes()) },
        onSelect = { preset -> onChange(ColorSettingChange.Preset(preset)) },
    )

    ReaderSlider(
        spec =
            ReaderSliderSpec(
                label = stringResource(R.string.manga_reader_contrast),
                range = ReaderColorMatrix.CONTRAST_RANGE,
            ),
        value = settings.contrast,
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
    ReaderSlider(
        spec =
            ReaderSliderSpec(
                label = stringResource(R.string.manga_reader_sharpen),
                range = SHARPEN_RANGE,
                step = SHARPEN_STEP,
            ),
        value = settings.sharpen,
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
    val context = LocalContext.current
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let { chosen -> currentOnFilePick(chosen.toString()) }
        }

    if (settings.lutName.isNotBlank()) {
        ReaderSwitchRow(
            label = stringResource(R.string.manga_reader_color_lut_named, settings.lutName),
            isChecked = settings.isLutEnabled,
            onCheckedChange = { isChecked -> onChange(ColorSettingChange.LutEnabled(isChecked)) },
        )
    }

    ActionRow(
        title = stringResource(R.string.manga_reader_color_lut_file),
        summary = settings.lutName.ifBlank { stringResource(R.string.manga_reader_color_lut_none) },
        onClick = { context.launchPicker { picker.launch(arrayOf(ANY_FILE)) } },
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
        ReaderSlider(
            spec = ReaderSliderSpec(label = stringResource(channel.nameRes), range = CHANNEL_RANGE),
            value = color.channel(channel.shift),
            // As in J2K, the colour channels wait for an opacity above 0.
            isEnabled = settings.isColorFilterEnabled && (channel == FilterChannel.ALPHA || isAlphaSet),
            onValueChange = { value ->
                onChange(ColorSettingChange.FilterColor(color.withChannel(shift = channel.shift, value = value)))
            },
        )
    }

    ReaderSheetHeading(text = stringResource(R.string.manga_reader_color_filter_blend_mode))
    ReaderChoiceChips(
        options = ColorFilterMode.entries,
        selected = settings.colorFilterMode,
        label = { option -> stringResource(option.labelRes()) },
        onSelect = { option -> onChange(ColorSettingChange.FilterMode(option)) },
    )
}

// One column with the sheet's spacing, so a group of rows emits a single layout.
@Composable
private fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(content = content)
}
