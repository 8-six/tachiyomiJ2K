package eu.kanade.tachiyomi.feature.reader.novel.overlays

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.NovelPaper
import eu.kanade.tachiyomi.core.ui.components.TachiFilterChip
import eu.kanade.tachiyomi.core.ui.components.TachiSwatch
import eu.kanade.tachiyomi.feature.reader.novel.R
import eu.kanade.tachiyomi.feature.reader.novel.components.appPaper
import eu.kanade.tachiyomi.feature.reader.novel.components.family
import eu.kanade.tachiyomi.feature.reader.novel.components.labelRes
import eu.kanade.tachiyomi.feature.reader.novel.components.paper
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelFont
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelFontsState
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderSettings
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderTheme
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelTextAlign
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderChoiceChips
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSettingsPanel
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSettingsSheet
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSheetHeading
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSlider
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSliderSpec
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSwitchRow
import eu.kanade.tachiyomi.feature.reader.shared.R as SharedR

private const val TENTHS = 10f
private const val HUNDREDTHS = 100f

/** The reader settings sheet. Every change applies to the open chapter at once. */
@Composable
internal fun NovelReaderSettingsSheet(
    settings: NovelReaderSettings,
    onEvent: (NovelReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
    fonts: NovelFontsState = NovelFontsState(),
) {
    ReaderSettingsSheet(
        onDismiss = { onEvent(NovelReaderEvent.SettingsSheetVisibilityChanged(isVisible = false)) },
        modifier = modifier,
    ) {
        NovelReaderSettingsPanel(settings = settings, fonts = fonts, onEvent = onEvent)
    }
}

/** What the sheet holds: how the reader behaves, then how the text looks. */
@Composable
internal fun NovelReaderSettingsPanel(
    settings: NovelReaderSettings,
    onEvent: (NovelReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
    fonts: NovelFontsState = NovelFontsState(),
) {
    val onChange: (NovelReaderSettings) -> Unit = { changed -> onEvent(NovelReaderEvent.SettingsChanged(changed)) }

    ReaderSettingsPanel(
        tabs = listOf(stringResource(SharedR.string.reader_general), stringResource(R.string.novel_reader_text)),
        // J2K's gear closes the sheet and opens the reader settings.
        onOpenSettings = {
            onEvent(NovelReaderEvent.SettingsSheetVisibilityChanged(isVisible = false))
            onEvent(NovelReaderEvent.ReaderSettingsClicked)
        },
        modifier = modifier,
    ) { tab ->
        if (tab == 0) {
            NovelGeneralSettings(settings = settings, onEvent = onEvent)
        } else {
            ThemeSection(settings = settings, onChange = onChange)
            FontSection(settings = settings, fonts = fonts, onEvent = onEvent)
            SizeSection(settings = settings, onChange = onChange)
            LayoutSection(settings = settings, onChange = onChange)
        }
    }
}

@Composable
private fun ThemeSection(
    settings: NovelReaderSettings,
    onChange: (NovelReaderSettings) -> Unit,
) {
    val spacing = LocalTachiSpacing.current

    Column(verticalArrangement = Arrangement.spacedBy(spacing.small)) {
        ReaderSheetHeading(text = stringResource(R.string.novel_reader_theme))
        SwatchRow(verticalAlignment = Alignment.Top) {
            val app = appPaper()

            NovelReaderTheme.entries.forEach { theme ->
                ThemeChoice(
                    theme = theme,
                    paper = settings.copy(theme = theme).paper(app),
                    isSelected = settings.theme == theme,
                    onClick = { onChange(settings.copy(theme = theme)) },
                )
            }
        }

        if (settings.theme == NovelReaderTheme.CUSTOM) NovelCustomColors(settings = settings, onChange = onChange)

        NovelSavedThemesRow(settings = settings, onChange = onChange)
    }
}

// Several papers look alike, so each swatch is named under it. A screen reader takes the name from the swatch.
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun ThemeChoice(
    theme: NovelReaderTheme,
    paper: NovelPaper,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val name = stringResource(theme.labelRes())

    Column(
        verticalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.extraSmall),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TachiSwatch(color = paper.background, label = name, isSelected = isSelected, onClick = onClick) {
            Text(
                text = stringResource(R.string.novel_reader_theme_sample),
                color = paper.text,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
            )
        }

        Text(
            text = name,
            modifier = Modifier.semantics { hideFromAccessibility() },
            style = MaterialTheme.typography.labelSmall,
            color =
                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun FontSection(
    settings: NovelReaderSettings,
    fonts: NovelFontsState,
    onEvent: (NovelReaderEvent) -> Unit,
) {
    val spacing = LocalTachiSpacing.current
    // A chosen font whose file is gone reads as the bundled one, as the text draws it.
    val isImported = fonts.fonts.any { font -> font.name == settings.importedFont }

    Column(verticalArrangement = Arrangement.spacedBy(spacing.small)) {
        ReaderSheetHeading(text = stringResource(R.string.novel_reader_font))
        FlowRow(
            modifier = Modifier.padding(horizontal = spacing.large).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(spacing.small),
            verticalArrangement = Arrangement.spacedBy(spacing.small),
        ) {
            NovelFont.entries.forEach { font ->
                TachiFilterChip(
                    selected = !isImported && settings.font == font,
                    onClick = {
                        onEvent(NovelReaderEvent.SettingsChanged(settings.copy(font = font, importedFont = null)))
                    },
                    label = { Text(text = stringResource(font.labelRes()), fontFamily = font.family(), maxLines = 1) },
                    modifier = Modifier.height(FilterChipDefaults.Height),
                )
            }
        }

        NovelImportedFontsRow(settings = settings, fonts = fonts, onEvent = onEvent)
    }
}

@Composable
private fun SizeSection(
    settings: NovelReaderSettings,
    onChange: (NovelReaderSettings) -> Unit,
) {
    val spacing = LocalTachiSpacing.current

    Column(verticalArrangement = Arrangement.spacedBy(spacing.small)) {
        ReaderSlider(
            spec =
                ReaderSliderSpec(
                    label = stringResource(R.string.novel_reader_text_size),
                    range = NovelReaderSettings.TextSizes,
                    valueText = stringResource(R.string.novel_reader_text_size_value, settings.textSize),
                ),
            value = settings.textSize,
            onValueChange = { value -> onChange(settings.copy(textSize = value)) },
        )

        ReaderSlider(
            spec =
                ReaderSliderSpec(
                    label = stringResource(R.string.novel_reader_line_height),
                    range = NovelReaderSettings.LineHeights,
                    valueText =
                        stringResource(
                            R.string.novel_reader_line_height_value,
                            settings.lineHeightTenths / TENTHS,
                        ),
                ),
            value = settings.lineHeightTenths,
            onValueChange = { value -> onChange(settings.copy(lineHeightTenths = value)) },
        )

        ReaderSlider(
            spec =
                ReaderSliderSpec(
                    label = stringResource(R.string.novel_reader_letter_spacing),
                    range = NovelReaderSettings.LetterSpacings,
                    valueText =
                        stringResource(
                            R.string.novel_reader_letter_spacing_value,
                            settings.letterSpacing / HUNDREDTHS,
                        ),
                ),
            value = settings.letterSpacing,
            onValueChange = { value -> onChange(settings.copy(letterSpacing = value)) },
        )
    }
}

@Composable
private fun LayoutSection(
    settings: NovelReaderSettings,
    onChange: (NovelReaderSettings) -> Unit,
) {
    val spacing = LocalTachiSpacing.current

    Column(verticalArrangement = Arrangement.spacedBy(spacing.small)) {
        ReaderSlider(
            spec =
                ReaderSliderSpec(
                    label = stringResource(R.string.novel_reader_indent),
                    range = NovelReaderSettings.Indents,
                    valueText = stringResource(R.string.novel_reader_indent_value, settings.indentTenths / TENTHS),
                ),
            value = settings.indentTenths,
            onValueChange = { value -> onChange(settings.copy(indentTenths = value)) },
        )

        ReaderSlider(
            spec =
                ReaderSliderSpec(
                    label = stringResource(R.string.novel_reader_paragraph_spacing),
                    range = NovelReaderSettings.ParagraphSpacings,
                    valueText =
                        stringResource(
                            R.string.novel_reader_paragraph_spacing_value,
                            settings.paragraphSpacingTenths / TENTHS,
                        ),
                ),
            value = settings.paragraphSpacingTenths,
            onValueChange = { value -> onChange(settings.copy(paragraphSpacingTenths = value)) },
        )

        ReaderSlider(
            spec =
                ReaderSliderSpec(
                    label = stringResource(R.string.novel_reader_horizontal_margin),
                    range = NovelReaderSettings.Margins,
                    valueText = stringResource(R.string.novel_reader_margin_value, settings.horizontalMargin),
                ),
            value = settings.horizontalMargin,
            onValueChange = { value -> onChange(settings.copy(horizontalMargin = value)) },
        )

        ReaderSlider(
            spec =
                ReaderSliderSpec(
                    label = stringResource(R.string.novel_reader_vertical_margin),
                    range = NovelReaderSettings.Margins,
                    valueText = stringResource(R.string.novel_reader_margin_value, settings.verticalMargin),
                ),
            value = settings.verticalMargin,
            onValueChange = { value -> onChange(settings.copy(verticalMargin = value)) },
        )

        AlignmentSection(settings = settings, onChange = onChange)
    }
}

@Composable
private fun ColumnScope.AlignmentSection(
    settings: NovelReaderSettings,
    onChange: (NovelReaderSettings) -> Unit,
) {
    ReaderSheetHeading(text = stringResource(R.string.novel_reader_alignment))
    ReaderChoiceChips(
        options = NovelTextAlign.entries,
        selected = settings.alignment,
        label = { align -> stringResource(align.labelRes()) },
        onSelect = { align -> onChange(settings.copy(alignment = align)) },
    )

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
