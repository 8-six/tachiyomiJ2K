package eu.kanade.tachiyomi.feature.reader.novel.overlays

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.NovelPapers
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiFilterChip
import eu.kanade.tachiyomi.core.ui.components.TachiModalBottomSheet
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
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReadingMode
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelTextAlign

const val NOVEL_READER_SETTINGS_TAG = "novel_reader_settings"

private const val TENTHS = 10f
private const val HUNDREDTHS = 100f

/** The reader settings sheet. Every change applies to the open chapter at once. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NovelReaderSettingsSheet(
    settings: NovelReaderSettings,
    onEvent: (NovelReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
    fonts: NovelFontsState = NovelFontsState(),
) {
    TachiModalBottomSheet(
        onDismissRequest = { onEvent(NovelReaderEvent.SettingsSheetVisibilityChanged(isVisible = false)) },
        modifier = modifier,
    ) {
        NovelReaderSettingsPanel(
            settings = settings,
            fonts = fonts,
            onEvent = onEvent,
            modifier = Modifier.verticalScroll(rememberScrollState()),
        )
    }
}

@Composable
internal fun NovelReaderSettingsPanel(
    settings: NovelReaderSettings,
    onEvent: (NovelReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
    fonts: NovelFontsState = NovelFontsState(),
) {
    val spacing = LocalTachiSpacing.current
    val onChange: (NovelReaderSettings) -> Unit = { changed -> onEvent(NovelReaderEvent.SettingsChanged(changed)) }

    Column(
        modifier = modifier.testTag(NOVEL_READER_SETTINGS_TAG).padding(bottom = spacing.large),
        verticalArrangement = Arrangement.spacedBy(spacing.small),
    ) {
        ReadingModeSection(settings = settings, onEvent = onEvent)
        ThemeSection(settings = settings, onChange = onChange)
        FontSection(settings = settings, fonts = fonts, onEvent = onEvent)
        SizeSection(settings = settings, onChange = onChange)
        LayoutSection(settings = settings, onChange = onChange)
        NovelDisplaySection(settings = settings, onChange = onChange)
    }
}

@Composable
private fun ReadingModeSection(
    settings: NovelReaderSettings,
    onEvent: (NovelReaderEvent) -> Unit,
) {
    val spacing = LocalTachiSpacing.current

    Column(verticalArrangement = Arrangement.spacedBy(spacing.small)) {
        SheetHeading(text = stringResource(R.string.novel_reader_reading_mode))
        Text(
            text = stringResource(R.string.novel_reader_for_this_series),
            modifier = Modifier.padding(horizontal = spacing.large),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            modifier = Modifier.padding(horizontal = spacing.large).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(spacing.small),
        ) {
            (listOf(null) + NovelReadingMode.entries).forEach { mode ->
                TachiFilterChip(
                    label = stringResource(mode.labelRes()),
                    selected = settings.seriesReadingMode == mode,
                    onClick = { onEvent(NovelReaderEvent.ReadingModeSelected(mode)) },
                )
            }
        }

        // novel_page_animation only means something in the paged mode, so J2K shows it only there.
        if (settings.readingMode == NovelReadingMode.PAGED) {
            SwitchRow(
                label = stringResource(R.string.novel_reader_page_animation),
                isChecked = settings.isPageAnimated,
                onCheckedChange = { isChecked ->
                    onEvent(NovelReaderEvent.SettingsChanged(settings.copy(isPageAnimated = isChecked)))
                },
            )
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
        SheetHeading(text = stringResource(R.string.novel_reader_theme))
        Row(
            modifier =
                Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = spacing.large)
                    .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(spacing.small),
        ) {
            val app = appPaper()

            NovelReaderTheme.entries.forEach { theme ->
                val paper = settings.copy(theme = theme).paper(app)

                Swatch(
                    color = paper.background,
                    label = stringResource(theme.labelRes()),
                    isSelected = settings.theme == theme,
                    onClick = { onChange(settings.copy(theme = theme)) },
                ) {
                    Text(
                        text = stringResource(R.string.novel_reader_theme_sample),
                        color = paper.text,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }

        if (settings.theme == NovelReaderTheme.CUSTOM) CustomColors(settings = settings, onChange = onChange)

        NovelSavedThemesRow(settings = settings, onChange = onChange)
    }
}

@Composable
private fun CustomColors(
    settings: NovelReaderSettings,
    onChange: (NovelReaderSettings) -> Unit,
) {
    val spacing = LocalTachiSpacing.current

    Column(verticalArrangement = Arrangement.spacedBy(spacing.small)) {
        SheetLabel(text = stringResource(R.string.novel_reader_background))
        SwatchRow {
            NovelPapers.CustomBackgrounds.forEachIndexed { index, color ->
                ColorSwatch(
                    color = color,
                    label = stringResource(R.string.novel_reader_color, index + 1),
                    isSelected = settings.customBackground == color.toArgb(),
                    onClick = { onChange(settings.copy(customBackground = color.toArgb())) },
                )
            }
        }

        SheetLabel(text = stringResource(R.string.novel_reader_text_color))
        SwatchRow {
            TachiFilterChip(
                label = stringResource(R.string.novel_reader_text_color_auto),
                selected = settings.customText == 0,
                onClick = { onChange(settings.copy(customText = 0)) },
                modifier = Modifier.padding(end = spacing.small),
            )
            NovelPapers.CustomTexts.forEachIndexed { index, color ->
                ColorSwatch(
                    color = color,
                    label = stringResource(R.string.novel_reader_color, index + 1),
                    isSelected = settings.customText == color.toArgb(),
                    onClick = { onChange(settings.copy(customText = color.toArgb())) },
                )
            }
        }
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
        SheetHeading(text = stringResource(R.string.novel_reader_font))
        FlowRow(
            modifier = Modifier.padding(horizontal = spacing.large).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(spacing.small),
        ) {
            NovelFont.entries.forEach { font ->
                FilterChip(
                    selected = !isImported && settings.font == font,
                    onClick = {
                        onEvent(NovelReaderEvent.SettingsChanged(settings.copy(font = font, importedFont = null)))
                    },
                    label = { Text(text = stringResource(font.labelRes()), fontFamily = font.family(), maxLines = 1) },
                    modifier = Modifier.heightIn(min = TachiTokens.TouchTarget),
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
        SettingSlider(
            label = stringResource(R.string.novel_reader_text_size),
            valueText = stringResource(R.string.novel_reader_text_size_value, settings.textSize),
            value = settings.textSize,
            range = NovelReaderSettings.TextSizes,
        ) { value -> onChange(settings.copy(textSize = value)) }

        SettingSlider(
            label = stringResource(R.string.novel_reader_line_height),
            valueText = stringResource(R.string.novel_reader_line_height_value, settings.lineHeightTenths / TENTHS),
            value = settings.lineHeightTenths,
            range = NovelReaderSettings.LineHeights,
        ) { value -> onChange(settings.copy(lineHeightTenths = value)) }

        SettingSlider(
            label = stringResource(R.string.novel_reader_letter_spacing),
            valueText = stringResource(R.string.novel_reader_letter_spacing_value, settings.letterSpacing / HUNDREDTHS),
            value = settings.letterSpacing,
            range = NovelReaderSettings.LetterSpacings,
        ) { value -> onChange(settings.copy(letterSpacing = value)) }
    }
}

@Composable
private fun LayoutSection(
    settings: NovelReaderSettings,
    onChange: (NovelReaderSettings) -> Unit,
) {
    val spacing = LocalTachiSpacing.current

    Column(verticalArrangement = Arrangement.spacedBy(spacing.small)) {
        SettingSlider(
            label = stringResource(R.string.novel_reader_indent),
            valueText = stringResource(R.string.novel_reader_indent_value, settings.indentTenths / TENTHS),
            value = settings.indentTenths,
            range = NovelReaderSettings.Indents,
        ) { value -> onChange(settings.copy(indentTenths = value)) }

        SettingSlider(
            label = stringResource(R.string.novel_reader_paragraph_spacing),
            valueText =
                stringResource(R.string.novel_reader_paragraph_spacing_value, settings.paragraphSpacingTenths / TENTHS),
            value = settings.paragraphSpacingTenths,
            range = NovelReaderSettings.ParagraphSpacings,
        ) { value -> onChange(settings.copy(paragraphSpacingTenths = value)) }

        SettingSlider(
            label = stringResource(R.string.novel_reader_horizontal_margin),
            valueText = stringResource(R.string.novel_reader_margin_value, settings.horizontalMargin),
            value = settings.horizontalMargin,
            range = NovelReaderSettings.Margins,
        ) { value -> onChange(settings.copy(horizontalMargin = value)) }

        SettingSlider(
            label = stringResource(R.string.novel_reader_vertical_margin),
            valueText = stringResource(R.string.novel_reader_margin_value, settings.verticalMargin),
            value = settings.verticalMargin,
            range = NovelReaderSettings.Margins,
        ) { value -> onChange(settings.copy(verticalMargin = value)) }

        SheetHeading(text = stringResource(R.string.novel_reader_alignment))
        // Chips wrap where segmented buttons would cut the longer translated labels.
        FlowRow(
            modifier = Modifier.padding(horizontal = spacing.large).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(spacing.small),
        ) {
            NovelTextAlign.entries.forEach { align ->
                TachiFilterChip(
                    label = stringResource(align.labelRes()),
                    selected = settings.alignment == align,
                    onClick = { onChange(settings.copy(alignment = align)) },
                )
            }
        }
    }
}
