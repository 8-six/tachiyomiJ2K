package eu.kanade.tachiyomi.feature.reader.novel.overlays

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiStepperRow
import eu.kanade.tachiyomi.feature.reader.novel.R
import eu.kanade.tachiyomi.feature.reader.novel.components.labelRes
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderSettings
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelTextAlign
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderChoiceRow
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSwitchRow

private const val TENTHS = 10f
private const val HUNDREDTHS = 100f

/** How the paragraphs are set, past the few settings the sheet opens with. */
@Composable
internal fun NovelTextRows(
    settings: NovelReaderSettings,
    onChange: (NovelReaderSettings) -> Unit,
) {
    ReaderChoiceRow(
        label = stringResource(R.string.novel_reader_alignment),
        options = NovelTextAlign.entries,
        selected = settings.alignment,
        optionLabel = { align -> stringResource(align.labelRes()) },
        onSelect = { align -> onChange(settings.copy(alignment = align)) },
    )
    SpacingRows(settings = settings, onChange = onChange)
    ReaderSwitchRow(
        label = stringResource(R.string.novel_reader_hyphenation),
        isChecked = settings.isHyphenated,
        onCheckedChange = { isChecked -> onChange(settings.copy(isHyphenated = isChecked)) },
    )
    ReaderSwitchRow(
        label = stringResource(R.string.novel_reader_bionic),
        isChecked = settings.isBionic,
        onCheckedChange = { isChecked -> onChange(settings.copy(isBionic = isChecked)) },
    )
}

@Composable
private fun SpacingRows(
    settings: NovelReaderSettings,
    onChange: (NovelReaderSettings) -> Unit,
) {
    TachiStepperRow(
        label = stringResource(R.string.novel_reader_paragraph_spacing),
        value = settings.paragraphSpacingTenths,
        range = NovelReaderSettings.ParagraphSpacings,
        valueText =
            stringResource(R.string.novel_reader_paragraph_spacing_value, settings.paragraphSpacingTenths / TENTHS),
        onValueChange = { value -> onChange(settings.copy(paragraphSpacingTenths = value)) },
    )
    TachiStepperRow(
        label = stringResource(R.string.novel_reader_indent),
        value = settings.indentTenths,
        range = NovelReaderSettings.Indents,
        valueText = stringResource(R.string.novel_reader_indent_value, settings.indentTenths / TENTHS),
        onValueChange = { value -> onChange(settings.copy(indentTenths = value)) },
    )
    TachiStepperRow(
        label = stringResource(R.string.novel_reader_letter_spacing),
        value = settings.letterSpacing,
        range = NovelReaderSettings.LetterSpacings,
        valueText = stringResource(R.string.novel_reader_letter_spacing_value, settings.letterSpacing / HUNDREDTHS),
        onValueChange = { value -> onChange(settings.copy(letterSpacing = value)) },
    )
    TachiStepperRow(
        label = stringResource(R.string.novel_reader_vertical_margin),
        value = settings.verticalMargin,
        range = NovelReaderSettings.Margins,
        valueText = stringResource(R.string.novel_reader_margin_value, settings.verticalMargin),
        onValueChange = { value -> onChange(settings.copy(verticalMargin = value)) },
    )
}
