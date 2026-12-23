package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.NovelPaper
import eu.kanade.tachiyomi.core.designsystem.theme.NovelPapers
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.toHex
import eu.kanade.tachiyomi.core.ui.components.NovelColorDialog
import eu.kanade.tachiyomi.core.ui.components.NovelLowContrastText
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.RestoreButton
import eu.kanade.tachiyomi.feature.settings.components.SettingsHighlight
import eu.kanade.tachiyomi.feature.settings.components.SettingsListItem
import eu.kanade.tachiyomi.feature.settings.components.SettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.SettingsTitle
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelColor
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelState
import eu.kanade.tachiyomi.feature.settings.state.color

private val ColorDot = 24.dp
private val ColorDotBorder = 1.dp
private const val OPAQUE = 0xFF shl 24

/** J2K's background and text color rows of the custom theme, which the reader sheet edits too. */
@Composable
internal fun SettingsNovelColorRows(
    novel: SettingsNovelState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    val background = novel.color(SettingsNovelColor.BACKGROUND)
    val text = novel.color(SettingsNovelColor.TEXT)
    val paper = customPaper(background = background, text = text)

    NovelColorRow(
        color = SettingsNovelColor.BACKGROUND,
        shown = paper.background,
        value = paper.background.toHex(),
        marks = marks,
    ) { onDismiss ->
        NovelColorDialog(
            title = stringResource(R.string.background_color),
            color = paper.background,
            swatches = NovelPapers.CustomBackgrounds,
            paper = { picked -> customPaper(background = picked?.toArgb() ?: background, text = text) },
            onPick = { picked ->
                onDismiss()
                picked?.let { color ->
                    onEvent(SettingsEvent.NovelColorChanged(SettingsNovelColor.BACKGROUND, color.toArgb()))
                }
            },
            onDismiss = onDismiss,
        )
    }

    NovelColorRow(
        color = SettingsNovelColor.TEXT,
        shown = paper.text,
        value = if (text == 0) stringResource(R.string.automatic) else paper.text.toHex(),
        marks = marks,
        isLowContrast = !paper.isReadable,
    ) { onDismiss ->
        NovelColorDialog(
            title = stringResource(R.string.novel_text_color),
            color = paper.text.takeUnless { text == 0 },
            swatches = NovelPapers.CustomTexts,
            paper = { picked -> customPaper(background = background, text = picked?.toArgb() ?: 0) },
            onPick = { picked ->
                onDismiss()
                onEvent(SettingsEvent.NovelColorChanged(SettingsNovelColor.TEXT, picked?.toArgb() ?: 0))
            },
            onDismiss = onDismiss,
            isAutomaticOffered = true,
        )
    }
}

@Suppress("LongParameterList") // One color, how it shows, the row's marks and the dialog it opens.
@Composable
private fun NovelColorRow(
    color: SettingsNovelColor,
    shown: Color,
    value: String,
    marks: SettingsMarks,
    isLowContrast: Boolean = false,
    dialog: @Composable (onDismiss: () -> Unit) -> Unit,
) {
    val isModified = color.item.key in marks.modifiedKeys
    var isDialogOpen by rememberSaveable { mutableStateOf(false) }

    SettingsHighlight(isHighlighted = color.item.key == marks.highlightKey) {
        SettingsListItem(
            supportingContent = {
                Column {
                    Text(text = value, color = MaterialTheme.colorScheme.primary)

                    if (isLowContrast) NovelLowContrastText()
                }
            },
            trailingContent = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isModified) {
                        RestoreButton(item = color.item, defaultLabel = defaultLabel(color), marks = marks)
                    }

                    Box(
                        modifier =
                            Modifier
                                .size(ColorDot)
                                .background(shown, CircleShape)
                                .border(ColorDotBorder, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                    )
                }
            },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = TachiTokens.TouchTarget)
                    .clickable(role = Role.Button) { isDialogOpen = true },
        ) {
            SettingsTitle(item = color.item, isModified = isModified)
        }
    }

    if (isDialogOpen) dialog { isDialogOpen = false }
}

@Composable
@ReadOnlyComposable
private fun defaultLabel(color: SettingsNovelColor): String =
    if (color.default == 0) stringResource(R.string.automatic) else Color(color.default).toHex()

// The page the novel reader draws for these stored values.
private fun customPaper(
    background: Int,
    text: Int,
): NovelPaper {
    val page = Color(background or OPAQUE)

    return NovelPaper(background = page, text = if (text == 0) NovelPapers.textFor(page) else Color(text))
}
