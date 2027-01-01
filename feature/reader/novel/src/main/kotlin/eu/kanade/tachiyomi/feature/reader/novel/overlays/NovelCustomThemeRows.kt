package eu.kanade.tachiyomi.feature.reader.novel.overlays

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.NovelPapers
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.tachiFoldExit
import eu.kanade.tachiyomi.core.designsystem.theme.tachiUnfoldEnter
import eu.kanade.tachiyomi.core.ui.components.NovelColorDialog
import eu.kanade.tachiyomi.core.ui.components.NovelLowContrastText
import eu.kanade.tachiyomi.core.ui.components.TachiColorSwatch
import eu.kanade.tachiyomi.core.ui.components.TachiDestructiveButton
import eu.kanade.tachiyomi.core.ui.components.TachiFilterChip
import eu.kanade.tachiyomi.core.ui.components.TachiOptionalRows
import eu.kanade.tachiyomi.core.ui.components.TachiSwatch
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.fadesAtEdges
import eu.kanade.tachiyomi.core.ui.components.tachiCard
import eu.kanade.tachiyomi.core.ui.components.tachiIndent
import eu.kanade.tachiyomi.feature.reader.novel.R
import eu.kanade.tachiyomi.feature.reader.novel.components.customPaper
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderSettings
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderTheme
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelSavedTheme
import eu.kanade.tachiyomi.feature.reader.novel.state.isShowing
import eu.kanade.tachiyomi.feature.reader.novel.state.isThemeSavable
import eu.kanade.tachiyomi.feature.reader.novel.state.withSavedThemeApplied
import eu.kanade.tachiyomi.feature.reader.novel.state.withThemeSaved
import eu.kanade.tachiyomi.feature.reader.novel.state.withoutSavedTheme

const val NOVEL_READER_PICK_BACKGROUND_TAG = "novel_reader_pick_background"
const val NOVEL_READER_PICK_TEXT_TAG = "novel_reader_pick_text"
const val NOVEL_READER_SAVE_THEME_TAG = "novel_reader_save_theme"
const val NOVEL_READER_DELETE_THEME_TAG = "novel_reader_delete_theme"

/** The custom theme's two colors and J2K's saved themes. Any pick shows the custom theme on the page. */
@Suppress("MultipleEmitters", "ComposeMultipleContentEmitters") // Each row is a card of the caller's group.
@Composable
internal fun NovelCustomThemeRows(
    settings: NovelReaderSettings,
    onChange: (NovelReaderSettings) -> Unit,
) {
    BackgroundColors(settings = settings, onChange = onChange)
    TextColors(settings = settings, onChange = onChange)

    TachiOptionalRows(value = settings.takeIf { it.savedThemes.isNotEmpty() }) { shown ->
        SavedThemes(settings = shown, onChange = onChange)
    }

    TachiOptionalRows(value = settings.takeIf { it.isThemeSavable || it.shownSavedTheme() != null }) { shown ->
        SavedThemeActions(settings = shown, onChange = onChange)
    }
}

@Composable
private fun BackgroundColors(
    settings: NovelReaderSettings,
    onChange: (NovelReaderSettings) -> Unit,
) {
    val background = settings.customPaper().background
    // Nothing is marked while the page shows another theme.
    val shown = background.takeIf { settings.theme == NovelReaderTheme.CUSTOM }
    var isPicking by rememberSaveable { mutableStateOf(false) }
    val pick = { color: Color ->
        onChange(settings.copy(theme = NovelReaderTheme.CUSTOM, customBackground = color.toArgb()))
    }

    SwatchCard(label = stringResource(R.string.novel_reader_background)) {
        PickSwatch(
            color = shown?.takeIf { it !in NovelPapers.CustomBackgrounds },
            onClick = { isPicking = true },
            modifier = Modifier.testTag(NOVEL_READER_PICK_BACKGROUND_TAG),
        )
        NovelPapers.CustomBackgrounds.forEachIndexed { index, color ->
            TachiColorSwatch(
                color = color,
                label = stringResource(R.string.novel_reader_color, index + 1),
                isSelected = shown == color,
                onClick = { pick(color) },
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
                color?.let(pick)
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
    val isShown = settings.theme == NovelReaderTheme.CUSTOM
    var isPicking by rememberSaveable { mutableStateOf(false) }
    val pick = { color: Color? ->
        onChange(settings.copy(theme = NovelReaderTheme.CUSTOM, customText = color?.toArgb() ?: 0))
    }

    SwatchCard(
        label = stringResource(R.string.novel_reader_text_color),
        note = {
            AnimatedVisibility(
                visible = isShown && !settings.customPaper().isReadable,
                enter = tachiUnfoldEnter(),
                exit = tachiFoldExit(),
            ) {
                NovelLowContrastText(modifier = Modifier.padding(horizontal = TachiTokens.ListHorizontalMargin))
            }
        },
    ) {
        TachiFilterChip(
            label = stringResource(R.string.novel_reader_text_color_auto),
            selected = isShown && text == null,
            onClick = { pick(null) },
        )
        PickSwatch(
            color = text?.takeIf { isShown && it !in NovelPapers.CustomTexts },
            onClick = { isPicking = true },
            modifier = Modifier.testTag(NOVEL_READER_PICK_TEXT_TAG),
        )
        NovelPapers.CustomTexts.forEachIndexed { index, color ->
            TachiColorSwatch(
                color = color,
                label = stringResource(R.string.novel_reader_color, index + 1),
                isSelected = isShown && text == color,
                onClick = { pick(color) },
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
                pick(color)
            },
            onDismiss = { isPicking = false },
            isAutomaticOffered = true,
        )
    }
}

@Composable
private fun SavedThemes(
    settings: NovelReaderSettings,
    onChange: (NovelReaderSettings) -> Unit,
) {
    SwatchCard(label = stringResource(R.string.novel_reader_saved_themes)) {
        for (saved in settings.savedThemes) {
            val background = Color(saved.background)

            TachiSwatch(
                color = background,
                label = stringResource(R.string.novel_reader_saved_theme, NovelSavedTheme.hex(saved.background)),
                isSelected = settings.isShowing(saved),
                onClick = { onChange(settings.withSavedThemeApplied(saved)) },
            ) {
                PaperSample(color = if (saved.text == 0) NovelPapers.textFor(background) else Color(saved.text))
            }
        }
    }
}

// The custom colors can be saved while they are new, and the saved theme on the page can be deleted.
@Composable
private fun SavedThemeActions(
    settings: NovelReaderSettings,
    onChange: (NovelReaderSettings) -> Unit,
) {
    val shown = settings.shownSavedTheme()

    // The label of the first button starts where the text of the other rows does.
    val inset = ButtonDefaults.TextButtonContentPadding.calculateLeftPadding(LocalLayoutDirection.current)

    FlowRow(
        modifier =
            Modifier
                .fillMaxWidth()
                .tachiCard()
                .tachiIndent()
                .padding(horizontal = TachiTokens.ListHorizontalMargin - inset),
    ) {
        if (settings.isThemeSavable) {
            TachiTextButton(
                onClick = { onChange(settings.withThemeSaved()) },
                modifier = Modifier.testTag(NOVEL_READER_SAVE_THEME_TAG),
            ) {
                Text(text = stringResource(R.string.novel_reader_save_theme))
            }
        }

        if (shown != null) {
            TachiDestructiveButton(
                onClick = { onChange(settings.withoutSavedTheme(shown)) },
                modifier = Modifier.testTag(NOVEL_READER_DELETE_THEME_TAG),
            ) {
                Text(text = stringResource(R.string.novel_reader_delete_saved_theme))
            }
        }
    }
}

private fun NovelReaderSettings.shownSavedTheme(): NovelSavedTheme? = savedThemes.firstOrNull(::isShowing)

// Colors under the [label] of what they paint. They scroll sideways, fading where there are more.
@Composable
private fun SwatchCard(
    label: String,
    note: @Composable () -> Unit = {},
    swatches: @Composable () -> Unit,
) {
    val spacing = LocalTachiSpacing.current
    val scroll = rememberScrollState()

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .tachiCard()
                .tachiIndent()
                .padding(vertical = spacing.small),
        verticalArrangement = Arrangement.spacedBy(spacing.small),
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = TachiTokens.ListHorizontalMargin),
            style = MaterialTheme.typography.bodyLarge,
        )
        Row(
            modifier =
                Modifier
                    .fadesAtEdges(scroll)
                    .horizontalScroll(scroll)
                    .padding(horizontal = TachiTokens.ListHorizontalMargin)
                    .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(spacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            swatches()
        }

        note()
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
