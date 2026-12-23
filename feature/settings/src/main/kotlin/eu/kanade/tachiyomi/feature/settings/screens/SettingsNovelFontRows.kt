package eu.kanade.tachiyomi.feature.settings.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.LifecycleResumeEffect
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsActionRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoice
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoiceRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.launchPicker
import eu.kanade.tachiyomi.feature.settings.state.NOVEL_FONT_NAMES
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelFont
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelFontStatus
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelState

const val SETTINGS_FONT_STATUS_TAG = "settings_font_status"

// In the order of NOVEL_FONT_NAMES.
private val BUNDLED_FONTS =
    listOf(
        R.string.novel_font_system,
        R.string.novel_font_serif,
        R.string.novel_font_monospace,
        R.string.novel_font_nunito,
    )

// Many document providers report no font type; the import checks the file itself, as J2K does.
private const val ANY_FILE = "*/*"

/** J2K's font list with the imported ones in it, the row that imports one, and the list that deletes one. */
@Composable
internal fun SettingsNovelFontRows(
    novel: SettingsNovelState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    // The reader sheet imports and deletes fonts too.
    LifecycleResumeEffect(onEvent) {
        onEvent(SettingsEvent.NovelFontsRequested)

        onPauseOrDispose {}
    }

    val values = NOVEL_FONT_NAMES + novel.importedFonts.map { font -> font.preferenceValue }

    SettingsChoiceRow(
        item = SettingsNovelItems.font,
        choice =
            SettingsChoice(
                options =
                    BUNDLED_FONTS.map { label -> stringResource(label) } +
                        novel.importedFonts.map { font -> font.label },
                // An imported font that is gone reads as the system font, as in the reader.
                selectedIndex = values.indexOf(novel.font).coerceAtLeast(0),
                defaultIndex = 0,
            ),
        onSelect = { index -> onEvent(SettingsEvent.NovelFontChanged(values[index])) },
        marks = marks,
    )
    ImportFontRow(status = novel.fontStatus, onEvent = onEvent, marks = marks)

    if (novel.importedFonts.isNotEmpty() || marks.highlightKey == SettingsNovelItems.importedFonts.key) {
        ImportedFontsRow(novel = novel, onEvent = onEvent, marks = marks)
    }
}

@Composable
private fun ImportFontRow(
    status: SettingsNovelFontStatus?,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    val context = LocalContext.current
    val currentOnEvent by rememberUpdatedState(onEvent)
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let { chosen -> currentOnEvent(SettingsEvent.NovelFontFileChosen(chosen.toString())) }
        }

    SettingsActionRow(
        item = SettingsNovelItems.importFont,
        onClick = { context.launchPicker { picker.launch(arrayOf(ANY_FILE)) } },
        marks = marks,
    )

    status?.let { shown ->
        Text(
            text = stringResource(shown.messageRes()),
            modifier =
                Modifier
                    .padding(horizontal = LocalTachiSpacing.current.large)
                    .semantics { liveRegion = LiveRegionMode.Polite }
                    .testTag(SETTINGS_FONT_STATUS_TAG),
            color =
                if (shown == SettingsNovelFontStatus.IMPORTED) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.error
                },
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun ImportedFontsRow(
    novel: SettingsNovelState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    var isListOpen by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    val asked = novel.importedFonts.firstOrNull { font -> font.name == deleting }

    SettingsActionRow(
        item = SettingsNovelItems.importedFonts,
        onClick = { isListOpen = novel.importedFonts.isNotEmpty() },
        marks = marks,
        summary =
            novel.importedFonts
                .joinToString { font -> font.label }
                .ifEmpty { stringResource(R.string.none) },
    )

    if (asked != null) {
        DeleteFontDialog(
            font = asked,
            onConfirm = {
                deleting = null
                onEvent(SettingsEvent.NovelFontDeleteRequested(asked.name))
            },
            onDismiss = { deleting = null },
        )
    } else if (isListOpen && novel.importedFonts.isNotEmpty()) {
        ImportedFontsDialog(
            novel = novel,
            onDelete = { font -> deleting = font.name },
            onDismiss = { isListOpen = false },
        )
    }
}

@Composable
private fun ImportedFontsDialog(
    novel: SettingsNovelState,
    onDelete: (SettingsNovelFont) -> Unit,
    onDismiss: () -> Unit,
) {
    TachiAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.novel_imported_fonts)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                novel.importedFonts.forEach { font ->
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = TachiTokens.TouchTarget),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = font.label,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { onDelete(font) }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.novel_font_delete_, font.label),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(text = stringResource(R.string.novel_fonts_close)) }
        },
    )
}

@Composable
private fun DeleteFontDialog(
    font: SettingsNovelFont,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    TachiAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.novel_font_delete_title_, font.label)) },
        text = { Text(text = stringResource(R.string.novel_font_delete_message)) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(text = stringResource(R.string.novel_font_delete)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(text = stringResource(android.R.string.cancel)) }
        },
    )
}

@StringRes
private fun SettingsNovelFontStatus.messageRes(): Int =
    when (this) {
        SettingsNovelFontStatus.IMPORTED -> R.string.novel_font_imported
        SettingsNovelFontStatus.UNSUPPORTED_TYPE -> R.string.novel_font_unsupported_type
        SettingsNovelFontStatus.NOT_A_FONT -> R.string.novel_font_not_a_font
        SettingsNovelFontStatus.TOO_LARGE -> R.string.novel_font_too_large
        SettingsNovelFontStatus.UNREADABLE -> R.string.novel_font_unreadable
    }
