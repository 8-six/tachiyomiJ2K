package eu.kanade.tachiyomi.feature.reader.novel.overlays

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.NovelPapers
import eu.kanade.tachiyomi.core.ui.components.TachiOutlinedButton
import eu.kanade.tachiyomi.core.ui.components.TachiSwatch
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.reader.novel.R
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderSettings
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelSavedTheme
import eu.kanade.tachiyomi.feature.reader.novel.state.isShowing
import eu.kanade.tachiyomi.feature.reader.novel.state.isThemeSavable
import eu.kanade.tachiyomi.feature.reader.novel.state.withSavedThemeApplied
import eu.kanade.tachiyomi.feature.reader.novel.state.withThemeSaved
import eu.kanade.tachiyomi.feature.reader.novel.state.withoutSavedTheme

const val NOVEL_READER_SAVE_THEME_TAG = "novel_reader_save_theme"
const val NOVEL_READER_DELETE_THEME_TAG = "novel_reader_delete_theme"

/**
 * J2K's saved themes: a tap shows one as the custom theme, Save keeps the custom colors, and the shown one can be
 * deleted. Nothing shows until there is a saved theme or the custom theme to save.
 */
@Composable
internal fun NovelSavedThemesRow(
    settings: NovelReaderSettings,
    onChange: (NovelReaderSettings) -> Unit,
) {
    val spacing = LocalTachiSpacing.current
    val shown = settings.savedThemes.firstOrNull(settings::isShowing)

    if (settings.savedThemes.isEmpty() && !settings.isThemeSavable) return

    Column(verticalArrangement = Arrangement.spacedBy(spacing.small)) {
        SheetLabel(text = stringResource(R.string.novel_reader_saved_themes))

        if (settings.savedThemes.isNotEmpty()) {
            SwatchRow {
                settings.savedThemes.forEach { saved ->
                    SavedThemeSwatch(
                        saved = saved,
                        isSelected = saved == shown,
                        onClick = { onChange(settings.withSavedThemeApplied(saved)) },
                    )
                }
            }
        }

        FlowRow(
            modifier = Modifier.padding(horizontal = spacing.large),
            horizontalArrangement = Arrangement.spacedBy(spacing.small),
        ) {
            if (settings.isThemeSavable) {
                TachiOutlinedButton(
                    onClick = { onChange(settings.withThemeSaved()) },
                    contentPadding = CompactButtonPadding,
                    modifier = Modifier.compactButton().testTag(NOVEL_READER_SAVE_THEME_TAG),
                ) {
                    Text(text = stringResource(R.string.novel_reader_save_theme))
                }
            }

            if (shown != null) {
                TachiTextButton(
                    onClick = { onChange(settings.withoutSavedTheme(shown)) },
                    contentPadding = CompactButtonPadding,
                    modifier = Modifier.compactButton().testTag(NOVEL_READER_DELETE_THEME_TAG),
                ) {
                    Text(text = stringResource(R.string.novel_reader_delete_saved_theme))
                }
            }
        }
    }
}

@Composable
private fun SavedThemeSwatch(
    saved: NovelSavedTheme,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val background = Color(saved.background)

    TachiSwatch(
        color = background,
        label = stringResource(R.string.novel_reader_saved_theme, NovelSavedTheme.hex(saved.background)),
        isSelected = isSelected,
        onClick = onClick,
    ) {
        Text(
            text = stringResource(R.string.novel_reader_theme_sample),
            color = if (saved.text == 0) NovelPapers.textFor(background) else Color(saved.text),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
        )
    }
}
