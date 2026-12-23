package eu.kanade.tachiyomi.feature.reader.novel.overlays

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.NovelPapers
import eu.kanade.tachiyomi.core.ui.components.NovelColorDialog
import eu.kanade.tachiyomi.core.ui.components.NovelLowContrastText
import eu.kanade.tachiyomi.core.ui.components.TachiColorSwatch
import eu.kanade.tachiyomi.core.ui.components.TachiFilterChip
import eu.kanade.tachiyomi.core.ui.components.TachiSwatch
import eu.kanade.tachiyomi.feature.reader.novel.R
import eu.kanade.tachiyomi.feature.reader.novel.components.customPaper
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderSettings

const val NOVEL_READER_PICK_BACKGROUND_TAG = "novel_reader_pick_background"
const val NOVEL_READER_PICK_TEXT_TAG = "novel_reader_pick_text"

/** The custom theme's two colors: a few offered ones, and any other one through J2K's hex dialog. */
@Composable
internal fun NovelCustomColors(
    settings: NovelReaderSettings,
    onChange: (NovelReaderSettings) -> Unit,
) {
    val spacing = LocalTachiSpacing.current

    Column(verticalArrangement = Arrangement.spacedBy(spacing.small)) {
        BackgroundColors(settings = settings, onChange = onChange)
        TextColors(settings = settings, onChange = onChange)

        if (!settings.customPaper().isReadable) {
            NovelLowContrastText(modifier = Modifier.padding(horizontal = spacing.large))
        }
    }
}

@Composable
private fun BackgroundColors(
    settings: NovelReaderSettings,
    onChange: (NovelReaderSettings) -> Unit,
) {
    val background = settings.customPaper().background
    var isPicking by rememberSaveable { mutableStateOf(false) }

    SheetLabel(text = stringResource(R.string.novel_reader_background))
    SwatchRow {
        PickSwatch(
            color = background.takeIf { it !in NovelPapers.CustomBackgrounds },
            onClick = { isPicking = true },
            modifier = Modifier.testTag(NOVEL_READER_PICK_BACKGROUND_TAG),
        )
        NovelPapers.CustomBackgrounds.forEachIndexed { index, color ->
            TachiColorSwatch(
                color = color,
                label = stringResource(R.string.novel_reader_color, index + 1),
                isSelected = background == color,
                onClick = { onChange(settings.copy(customBackground = color.toArgb())) },
            )
        }
    }

    if (isPicking) {
        NovelColorDialog(
            title = stringResource(R.string.novel_reader_background),
            color = background,
            swatches = NovelPapers.CustomBackgrounds,
            paper = { color -> settings.copy(customBackground = (color ?: background).toArgb()).customPaper() },
            onPick = { color ->
                isPicking = false
                color?.let { picked -> onChange(settings.copy(customBackground = picked.toArgb())) }
            },
            onDismiss = { isPicking = false },
        )
    }
}

@Composable
private fun TextColors(
    settings: NovelReaderSettings,
    onChange: (NovelReaderSettings) -> Unit,
) {
    // Null is J2K's 0: a color picked from the background.
    val text = Color(settings.customText).takeUnless { settings.customText == 0 }
    var isPicking by rememberSaveable { mutableStateOf(false) }

    SheetLabel(text = stringResource(R.string.novel_reader_text_color))
    SwatchRow {
        TachiFilterChip(
            label = stringResource(R.string.novel_reader_text_color_auto),
            selected = text == null,
            onClick = { onChange(settings.copy(customText = 0)) },
            modifier = Modifier.padding(end = LocalTachiSpacing.current.small),
        )
        PickSwatch(
            color = text?.takeIf { it !in NovelPapers.CustomTexts },
            onClick = { isPicking = true },
            modifier = Modifier.testTag(NOVEL_READER_PICK_TEXT_TAG),
        )
        NovelPapers.CustomTexts.forEachIndexed { index, color ->
            TachiColorSwatch(
                color = color,
                label = stringResource(R.string.novel_reader_color, index + 1),
                isSelected = text == color,
                onClick = { onChange(settings.copy(customText = color.toArgb())) },
            )
        }
    }

    if (isPicking) {
        NovelColorDialog(
            title = stringResource(R.string.novel_reader_text_color),
            color = text,
            swatches = NovelPapers.CustomTexts,
            paper = { color -> settings.copy(customText = color?.toArgb() ?: 0).customPaper() },
            onPick = { color ->
                isPicking = false
                onChange(settings.copy(customText = color?.toArgb() ?: 0))
            },
            onDismiss = { isPicking = false },
            isAutomaticOffered = true,
        )
    }
}

// Opens the dialog; it shows [color] as the picked one when the offered swatches do not have it.
@Composable
private fun PickSwatch(
    color: Color?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(R.string.novel_reader_custom_color)

    if (color == null) {
        TachiSwatch(
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            label = label,
            isSelected = false,
            onClick = onClick,
            modifier = modifier,
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    } else {
        TachiColorSwatch(color = color, label = label, isSelected = true, onClick = onClick, modifier = modifier)
    }
}
