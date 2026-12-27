package eu.kanade.tachiyomi.feature.reader.novel.overlays

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiGroupBreak
import eu.kanade.tachiyomi.core.ui.components.TachiGroupTitle
import eu.kanade.tachiyomi.core.ui.components.TachiStepperRow
import eu.kanade.tachiyomi.feature.reader.novel.R
import eu.kanade.tachiyomi.feature.reader.novel.components.labelRes
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelFontsState
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderSettings
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReadingMode
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderBrightnessRow
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderChoiceRow
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderFold
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSettingsPanel
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSettingsSheet
import eu.kanade.tachiyomi.feature.reader.shared.R as SharedR

private const val TENTHS = 10f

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

/** What the sheet holds: what a reader changes most, how the text is set, the screen, then the rest in folds. */
@Composable
internal fun NovelReaderSettingsPanel(
    settings: NovelReaderSettings,
    onEvent: (NovelReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
    fonts: NovelFontsState = NovelFontsState(),
) {
    val onChange: (NovelReaderSettings) -> Unit = { changed -> onEvent(NovelReaderEvent.SettingsChanged(changed)) }

    ReaderSettingsPanel(
        folds =
            listOf(
                autoScrollFold(settings = settings, onChange = onChange),
                customThemeFold(settings = settings, onChange = onChange),
            ),
        // J2K's gear closes the sheet and opens the reader settings.
        onOpenSettings = {
            onEvent(NovelReaderEvent.SettingsSheetVisibilityChanged(isVisible = false))
            onEvent(NovelReaderEvent.ReaderSettingsClicked)
        },
        modifier = modifier,
    ) {
        LookRows(settings = settings, onChange = onChange)
        TachiGroupBreak()
        PageRows(settings = settings, fonts = fonts, onEvent = onEvent, onChange = onChange)
        TachiGroupTitle(title = stringResource(R.string.novel_reader_text))
        NovelTextRows(settings = settings, onChange = onChange)
        TachiGroupTitle(title = stringResource(SharedR.string.reader_display))
        NovelScreenRows(settings = settings, onChange = onChange)
    }
}

@Composable
private fun LookRows(
    settings: NovelReaderSettings,
    onChange: (NovelReaderSettings) -> Unit,
) {
    TachiStepperRow(
        label = stringResource(R.string.novel_reader_text_size),
        value = settings.textSize,
        range = NovelReaderSettings.TextSizes,
        valueText = stringResource(R.string.novel_reader_text_size_value, settings.textSize),
        onValueChange = { value -> onChange(settings.copy(textSize = value)) },
    )
    NovelThemeRow(settings = settings, onChange = onChange)
    ReaderBrightnessRow(
        brightness = settings.brightness,
        onChange = { brightness -> onChange(settings.copy(brightness = brightness)) },
    )
}

@Composable
private fun PageRows(
    settings: NovelReaderSettings,
    fonts: NovelFontsState,
    onEvent: (NovelReaderEvent) -> Unit,
    onChange: (NovelReaderSettings) -> Unit,
) {
    TachiStepperRow(
        label = stringResource(R.string.novel_reader_line_height),
        value = settings.lineHeightTenths,
        range = NovelReaderSettings.LineHeights,
        valueText = stringResource(R.string.novel_reader_line_height_value, settings.lineHeightTenths / TENTHS),
        onValueChange = { value -> onChange(settings.copy(lineHeightTenths = value)) },
    )
    TachiStepperRow(
        label = stringResource(R.string.novel_reader_horizontal_margin),
        value = settings.horizontalMargin,
        range = NovelReaderSettings.Margins,
        valueText = stringResource(R.string.novel_reader_margin_value, settings.horizontalMargin),
        onValueChange = { value -> onChange(settings.copy(horizontalMargin = value)) },
    )
    NovelFontRow(settings = settings, fonts = fonts, onEvent = onEvent)
    ReaderChoiceRow(
        label = stringResource(SharedR.string.reader_reading_mode),
        options = listOf(null) + NovelReadingMode.entries,
        selected = settings.seriesReadingMode,
        optionLabel = { mode -> stringResource(mode.labelRes()) },
        onSelect = { mode -> onEvent(NovelReaderEvent.ReadingModeSelected(mode)) },
    )
}

@Composable
private fun autoScrollFold(
    settings: NovelReaderSettings,
    onChange: (NovelReaderSettings) -> Unit,
): ReaderFold =
    ReaderFold(
        label = stringResource(SharedR.string.reader_auto_scroll),
        summary = stringResource(SharedR.string.reader_speed_summary, settings.autoScrollSpeed),
    ) {
        TachiStepperRow(
            label = stringResource(SharedR.string.reader_speed),
            value = settings.autoScrollSpeed,
            range = NovelReaderSettings.AutoScrollSpeeds,
            valueText = settings.autoScrollSpeed.toString(),
            onValueChange = { value -> onChange(settings.copy(autoScrollSpeed = value)) },
        )
    }

@Composable
private fun customThemeFold(
    settings: NovelReaderSettings,
    onChange: (NovelReaderSettings) -> Unit,
): ReaderFold {
    val count = settings.savedThemes.size

    return ReaderFold(
        label = stringResource(R.string.novel_reader_custom_theme),
        summary =
            if (count == 0) {
                stringResource(R.string.novel_reader_no_saved_themes)
            } else {
                pluralStringResource(R.plurals.novel_reader_saved_theme_count, count, count)
            },
    ) {
        NovelCustomThemeRows(settings = settings, onChange = onChange)
    }
}
