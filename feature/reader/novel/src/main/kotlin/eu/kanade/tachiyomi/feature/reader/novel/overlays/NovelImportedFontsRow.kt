package eu.kanade.tachiyomi.feature.reader.novel.overlays

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.FilterChipDefaults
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
import eu.kanade.tachiyomi.core.ui.components.TachiFilterChip
import eu.kanade.tachiyomi.core.ui.components.TachiOutlinedButton
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.launchPicker
import eu.kanade.tachiyomi.feature.reader.novel.R
import eu.kanade.tachiyomi.feature.reader.novel.components.importedFontFamily
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelFontEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelFontProblem
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelFontsState
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelImportedFont
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderSettings

const val NOVEL_READER_IMPORT_FONT_TAG = "novel_reader_import_font"
const val NOVEL_READER_REMOVE_FONT_TAG = "novel_reader_remove_font"
const val NOVEL_READER_FONT_PROBLEM_TAG = "novel_reader_font_problem"

// Fonts come from any document provider, many of which do not report a font type; the import checks the file itself.
private const val ANY_FILE = "*/*"

/** The fonts the user imported, the system picker to add one, and removal of the chosen one after a confirmation. */
@Composable
internal fun NovelImportedFontsRow(
    settings: NovelReaderSettings,
    fonts: NovelFontsState,
    onEvent: (NovelReaderEvent) -> Unit,
) {
    val spacing = LocalTachiSpacing.current
    val currentOnEvent by rememberUpdatedState(onEvent)
    val context = LocalContext.current
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let { chosen -> currentOnEvent(NovelFontEvent.FontImportRequested(chosen.toString())) }
        }

    val selected = fonts.fonts.firstOrNull { font -> font.name == settings.importedFont }
    var removing by rememberSaveable { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(spacing.small)) {
        if (fonts.fonts.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.padding(horizontal = spacing.large).selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(spacing.small),
            ) {
                fonts.fonts.forEach { font ->
                    val chosen = settings.copy(importedFont = font.name)

                    ImportedFontChip(
                        font = font,
                        isSelected = font == selected,
                        onClick = { onEvent(NovelReaderEvent.SettingsChanged(chosen)) },
                    )
                }
            }
        }

        FlowRow(
            modifier = Modifier.padding(horizontal = spacing.large),
            horizontalArrangement = Arrangement.spacedBy(spacing.small),
        ) {
            TachiOutlinedButton(
                onClick = { context.launchPicker { picker.launch(arrayOf(ANY_FILE)) } },
                contentPadding = CompactButtonPadding,
                modifier = Modifier.compactButton().testTag(NOVEL_READER_IMPORT_FONT_TAG),
            ) {
                Text(text = stringResource(R.string.novel_reader_import_font))
            }

            if (selected != null) {
                TachiTextButton(
                    onClick = { removing = selected.name },
                    contentPadding = CompactButtonPadding,
                    modifier = Modifier.compactButton().testTag(NOVEL_READER_REMOVE_FONT_TAG),
                ) {
                    Text(text = stringResource(R.string.novel_reader_remove_font))
                }
            }
        }

        fonts.problem?.let { problem -> FontProblem(problem) }
    }

    fonts.fonts.firstOrNull { font -> font.name == removing }?.let { font ->
        RemoveFontDialog(
            font = font,
            onConfirm = {
                removing = null
                onEvent(NovelFontEvent.FontDeleteRequested(font.name))
            },
            onDismiss = { removing = null },
        )
    }
}

@Composable
private fun ImportedFontChip(
    font: NovelImportedFont,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    // A missing or broken file shows its name in the default family, so it can still be picked and removed.
    val family = remember(font.path) { importedFontFamily(font.path) }

    TachiFilterChip(
        selected = isSelected,
        onClick = onClick,
        label = { Text(text = font.displayName, fontFamily = family ?: FontFamily.Default, maxLines = 1) },
        modifier = Modifier.height(FilterChipDefaults.Height),
    )
}

@Composable
private fun FontProblem(problem: NovelFontProblem) {
    Text(
        text = stringResource(R.string.novel_reader_font_not_imported, stringResource(problem.reasonRes())),
        modifier =
            Modifier
                .padding(horizontal = LocalTachiSpacing.current.large)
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
            TachiDestructiveButton(onClick = onConfirm) { Text(text = stringResource(R.string.novel_reader_remove)) }
        },
        dismissButton = {
            TachiTextButton(onClick = onDismiss) { Text(text = stringResource(R.string.novel_reader_cancel)) }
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
