package eu.kanade.tachiyomi.feature.reader.manga.overlays

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.TextUnit
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiOptionalRows
import eu.kanade.tachiyomi.core.ui.components.TachiStepperRow
import eu.kanade.tachiyomi.core.ui.components.TachiValueRow
import eu.kanade.tachiyomi.core.ui.components.launchPicker
import eu.kanade.tachiyomi.core.ui.components.tachiCard
import eu.kanade.tachiyomi.core.ui.components.tachiIndent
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
import eu.kanade.tachiyomi.feature.reader.manga.state.channel
import eu.kanade.tachiyomi.feature.reader.manga.state.withChannel
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderChoiceRow
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderFold
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSliderRow
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSwitchRow
import eu.kanade.tachiyomi.feature.reader.shared.lut.CubeLutProblem
import eu.kanade.tachiyomi.feature.reader.shared.lut.reasonRes
import eu.kanade.tachiyomi.feature.reader.shared.R as SharedR

const val MANGA_READER_LUT_FILE_TAG = "manga_reader_lut_file"
const val MANGA_READER_LUT_PROBLEM_TAG = "manga_reader_lut_problem"

// J2K's sharpening moves in steps of 5.
private const val SHARPEN_STEP = 5

// .cube files have no registered MIME type, so the picker offers every file, as in J2K.
private const val ANY_FILE = "*/*"

private const val CHANNEL_MAX = 255
private val CHANNEL_RANGE = 0..CHANNEL_MAX

/**
 * J2K's filter tab without the brightness: the preset and the contrast, sharpening and the color LUT where the GPU
 * shader runs, the two plain filters, the reader's own one and HDR pages.
 */
@Composable
internal fun colorFold(
    settings: MangaReaderSettings,
    lutProblem: CubeLutProblem?,
    onChange: (ColorSettingChange) -> Unit,
    onLutFilePick: (uri: String) -> Unit,
): ReaderFold =
    ReaderFold(
        label = stringResource(R.string.manga_reader_color),
        summary = colorSummary(settings),
    ) {
        AdjustmentRows(settings = settings, onChange = onChange)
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
        ReaderSwitchRow(
            label = stringResource(R.string.manga_reader_custom_color_filter),
            isChecked = settings.isColorFilterEnabled,
            onCheckedChange = { isChecked -> onChange(ColorSettingChange.ColorFilterEnabled(isChecked)) },
        )

        TachiOptionalRows(isVisible = settings.isColorFilterEnabled) {
            CustomFilterRows(settings = settings, onChange = onChange)
        }

        if (isHdrSupported()) {
            ReaderSwitchRow(
                label = stringResource(R.string.manga_reader_hdr_pages),
                isChecked = settings.isHdr,
                onCheckedChange = { isChecked -> onChange(ColorSettingChange.Hdr(isChecked)) },
            )
        }

        if (isPageShaderSupported) {
            LutRows(settings = settings, problem = lutProblem, onChange = onChange, onFilePick = onLutFilePick)
        }
    }

// What changes the colors of the page now, by name.
@Composable
private fun colorSummary(settings: MangaReaderSettings): String {
    val contrast = stringResource(R.string.manga_reader_contrast)
    val sharpen = stringResource(R.string.manga_reader_sharpen)

    return listOfNotNull(
        settings.colorPreset.takeIf { it != ColorPreset.NONE }?.let { preset -> stringResource(preset.labelRes()) },
        settings.contrast.takeIf { it != 0 }?.let { amount ->
            stringResource(R.string.manga_reader_setting_amount, contrast, amount)
        },
        settings.sharpen.takeIf { isPageShaderSupported && it != 0 }?.let { amount ->
            stringResource(R.string.manga_reader_setting_amount, sharpen, amount)
        },
        stringResource(R.string.manga_reader_grayscale).takeIf { settings.isGrayscale },
        stringResource(R.string.manga_reader_inverted_colors).takeIf { settings.isColorInverted },
        stringResource(R.string.manga_reader_custom_color_filter).takeIf { settings.isColorFilterEnabled },
        settings.lutName.takeIf { isPageShaderSupported && settings.isLutEnabled && it.isNotBlank() },
    ).joinToString(SUMMARY_SEPARATOR).ifEmpty { stringResource(R.string.manga_reader_no_filter) }
}

@Composable
private fun AdjustmentRows(
    settings: MangaReaderSettings,
    onChange: (ColorSettingChange) -> Unit,
) {
    ReaderChoiceRow(
        label = stringResource(R.string.manga_reader_color_preset),
        options = ColorPreset.entries,
        selected = settings.colorPreset,
        optionLabel = { preset -> stringResource(preset.labelRes()) },
        onSelect = { preset -> onChange(ColorSettingChange.Preset(preset)) },
    )
    TachiStepperRow(
        label = stringResource(R.string.manga_reader_contrast),
        value = settings.contrast,
        range = ReaderColorMatrix.CONTRAST_RANGE,
        valueText = settings.contrast.toString(),
        onValueChange = { value -> onChange(ColorSettingChange.Contrast(value)) },
    )

    // Sharpening runs in the page shader, so it shows only where the shader does (API 33+).
    if (isPageShaderSupported) {
        TachiStepperRow(
            label = stringResource(R.string.manga_reader_sharpen),
            value = settings.sharpen,
            range = SHARPEN_RANGE,
            valueText = settings.sharpen.toString(),
            onValueChange = { value -> onChange(ColorSettingChange.Sharpen(value)) },
            step = SHARPEN_STEP,
        )
    }
}

@Composable
private fun CustomFilterRows(
    settings: MangaReaderSettings,
    onChange: (ColorSettingChange) -> Unit,
) {
    val color = settings.colorFilterValue
    val isAlphaSet = color.channel(FilterChannel.ALPHA.shift) > 0
    val labels = FilterChannel.entries.associateWith { channel -> stringResource(channel.nameRes) }
    val labelWidth = widestOf(labels.values.toList())

    for (channel in FilterChannel.entries) {
        ReaderSliderRow(
            label = labels.getValue(channel),
            value = color.channel(channel.shift),
            range = CHANNEL_RANGE,
            onValueChange = { value ->
                onChange(ColorSettingChange.FilterColor(color.withChannel(shift = channel.shift, value = value)))
            },
            // As in J2K, the color channels wait for an opacity above 0.
            isEnabled = channel == FilterChannel.ALPHA || isAlphaSet,
            labelWidth = labelWidth,
        )
    }

    ReaderChoiceRow(
        label = stringResource(R.string.manga_reader_color_filter_blend_mode),
        options = ColorFilterMode.entries,
        selected = settings.colorFilterMode,
        optionLabel = { option -> stringResource(option.labelRes()) },
        onSelect = { option -> onChange(ColorSettingChange.FilterMode(option)) },
    )
}

// The sliders start at one place, after the longest name in the app's language.
@Suppress("UnstableCollections") // Lists are allowlisted as stable in config/compose-stability.conf.
@Composable
private fun widestOf(labels: List<String>): TextUnit {
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.bodyLarge
    val width = labels.maxOf { label -> measurer.measure(text = label, style = style).size.width }

    return with(LocalDensity.current) { width.toSp() }
}

// J2K shows the switch once a file was chosen; the file row picks a new one, which turns the LUT on.
@Composable
private fun LutRows(
    settings: MangaReaderSettings,
    problem: CubeLutProblem?,
    onChange: (ColorSettingChange) -> Unit,
    onFilePick: (uri: String) -> Unit,
) {
    val currentOnFilePick by rememberUpdatedState(onFilePick)
    val context = LocalContext.current
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let { chosen -> currentOnFilePick(chosen.toString()) }
        }

    TachiOptionalRows(value = settings.lutName.ifBlank { null }) { name ->
        ReaderSwitchRow(
            label = stringResource(R.string.manga_reader_color_lut_named, name),
            isChecked = settings.isLutEnabled,
            onCheckedChange = { isChecked -> onChange(ColorSettingChange.LutEnabled(isChecked)) },
        )
    }

    TachiValueRow(
        label = stringResource(R.string.manga_reader_color_lut_file),
        value = settings.lutName.ifBlank { stringResource(R.string.manga_reader_color_lut_none) },
        onClick = { context.launchPicker { picker.launch(arrayOf(ANY_FILE)) } },
        modifier = Modifier.testTag(MANGA_READER_LUT_FILE_TAG),
        role = Role.Button,
        icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
    )

    problem?.let { found -> LutProblem(found) }
}

@Composable
private fun LutProblem(problem: CubeLutProblem) {
    Text(
        text = stringResource(SharedR.string.reader_color_lut_invalid, stringResource(problem.reasonRes())),
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics { liveRegion = LiveRegionMode.Polite }
                .testTag(MANGA_READER_LUT_PROBLEM_TAG)
                .tachiCard()
                .tachiIndent()
                .padding(
                    horizontal = TachiTokens.ListHorizontalMargin,
                    vertical = LocalTachiSpacing.current.small,
                ),
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodyMedium,
    )
}
