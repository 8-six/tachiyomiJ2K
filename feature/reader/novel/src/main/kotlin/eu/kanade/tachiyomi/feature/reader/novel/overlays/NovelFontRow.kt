package eu.kanade.tachiyomi.feature.reader.novel.overlays

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiDestructiveButton
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiRadioRow
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.TachiValueRow
import eu.kanade.tachiyomi.core.ui.components.launchPicker
import eu.kanade.tachiyomi.feature.reader.novel.R
import eu.kanade.tachiyomi.feature.reader.novel.components.family
import eu.kanade.tachiyomi.feature.reader.novel.components.importedFontFamily
import eu.kanade.tachiyomi.feature.reader.novel.components.labelRes
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelFont
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelFontEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelFontProblem
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelFontsState
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelImportedFont
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderSettings
import eu.kanade.tachiyomi.core.ui.R as UiR

const val NOVEL_READER_IMPORT_FONT_TAG = "novel_reader_import_font"
const val NOVEL_READER_FONT_PROBLEM_TAG = "novel_reader_font_problem"

// Fonts come from any document provider, many of which do not report a font type; the import checks the file itself.
private const val ANY_FILE = "*/*"

/** The font in use, and the dialog that picks, imports and removes them. */
@Composable
internal fun NovelFontRow(
    settings: NovelReaderSettings,
    fonts: NovelFontsState,
    onEvent: (NovelReaderEvent) -> Unit,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    var removing by rememberSaveable { mutableStateOf<String?>(null) }
    // A chosen font whose file is gone reads as the bundled one, as the text draws it.
    val imported = fonts.fonts.firstOrNull { font -> font.name == settings.importedFont }
    val removed = fonts.fonts.firstOrNull { font -> font.name == removing }

    TachiValueRow(
        label = stringResource(R.string.novel_reader_font),
        value = imported?.displayName ?: stringResource(settings.font.labelRes()),
        onClick = { isOpen = true },
    )

    // One dialog at a time: the question about a font takes the place of the list, and gives it back.
    if (removed != null) {
        RemoveFontDialog(
            font = removed,
            onConfirm = {
                removing = null
                onEvent(NovelFontEvent.FontDeleteRequested(removed.name))
            },
            onDismiss = { removing = null },
        )
    } else if (isOpen) {
        FontDialog(
            selected = settings.font.takeIf { imported == null },
            imported = imported,
            fonts = fonts,
            onPick = { font, importedName ->
                isOpen = false
                onEvent(NovelReaderEvent.SettingsChanged(settings.copy(font = font, importedFont = importedName)))
            },
            onImport = { uri -> onEvent(NovelFontEvent.FontImportRequested(uri)) },
            onRemove = { font -> removing = font.name },
            onDismiss = { isOpen = false },
            bundled = settings.font,
        )
    }
}

@Suppress("LongParameterList") // The fonts, the one in use and what can be done with them.
@Composable
private fun FontDialog(
    selected: NovelFont?,
    imported: NovelImportedFont?,
    fonts: NovelFontsState,
    bundled: NovelFont,
    onPick: (font: NovelFont, importedName: String?) -> Unit,
    onImport: (uri: String) -> Unit,
    onRemove: (NovelImportedFont) -> Unit,
    onDismiss: () -> Unit,
) {
    TachiAlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TachiTextButton(onClick = onDismiss) { Text(text = stringResource(UiR.string.ui_cancel)) }
        },
        dismissButton = { ImportFontButton(onImport = onImport) },
        title = { Text(text = stringResource(R.string.novel_reader_font)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()).selectableGroup()) {
                for (font in NovelFont.entries) {
                    TachiRadioRow(isSelected = font == selected, onClick = { onPick(font, null) }) {
                        Text(text = stringResource(font.labelRes()), fontFamily = font.family())
                    }
                }

                for (font in fonts.fonts) {
                    ImportedFontRow(
                        font = font,
                        isSelected = font == imported,
                        onClick = { onPick(bundled, font.name) },
                        onRemove = { onRemove(font) },
                    )
                }

                fonts.problem?.let { problem -> FontProblem(problem) }
            }
        },
    )
}

@Composable
private fun ImportFontButton(onImport: (uri: String) -> Unit) {
    val currentOnImport by rememberUpdatedState(onImport)
    val context = LocalContext.current
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let { chosen -> currentOnImport(chosen.toString()) }
        }

    TachiTextButton(
        onClick = { context.launchPicker { picker.launch(arrayOf(ANY_FILE)) } },
        modifier = Modifier.testTag(NOVEL_READER_IMPORT_FONT_TAG),
    ) {
        Text(text = stringResource(R.string.novel_reader_import_font))
    }
}

@Composable
private fun ImportedFontRow(
    font: NovelImportedFont,
    isSelected: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    // A missing or broken file shows its name in the default family, so it can still be picked and removed.
    val family = remember(font.path) { importedFontFamily(font.path) }

    TachiRadioRow(isSelected = isSelected, onClick = onClick) {
        Text(text = font.displayName, modifier = Modifier.weight(1f), fontFamily = family ?: FontFamily.Default)
        TachiIconButton(
            icon = Icons.Outlined.Delete,
            contentDescription = stringResource(R.string.novel_reader_remove_font, font.displayName),
            onClick = onRemove,
        )
    }
}

@Composable
private fun FontProblem(problem: NovelFontProblem) {
    Text(
        text = stringResource(R.string.novel_reader_font_not_imported, stringResource(problem.reasonRes())),
        modifier =
            Modifier
                .padding(top = LocalTachiSpacing.current.small)
                .semantics { liveRegion = LiveRegionMode.Polite }
                .testTag(NOVEL_READER_FONT_PROBLEM_TAG),
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
private fun RemoveFontDialog(
    font: NovelImportedFont,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    TachiAlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TachiDestructiveButton(onClick = onConfirm) { Text(text = stringResource(UiR.string.ui_remove)) }
        },
        dismissButton = {
            TachiTextButton(onClick = onDismiss) { Text(text = stringResource(UiR.string.ui_cancel)) }
        },
        title = { Text(text = stringResource(R.string.novel_reader_remove_font_title, font.displayName)) },
        text = { Text(text = stringResource(R.string.novel_reader_remove_font_message)) },
    )
}

private fun NovelFontProblem.reasonRes(): Int =
    when (this) {
        NovelFontProblem.UNSUPPORTED_TYPE -> R.string.novel_reader_font_problem_type
        NovelFontProblem.NOT_A_FONT -> R.string.novel_reader_font_problem_not_font
        NovelFontProblem.TOO_LARGE -> R.string.novel_reader_font_problem_too_large
        NovelFontProblem.UNREADABLE -> R.string.novel_reader_font_problem_unreadable
    }
