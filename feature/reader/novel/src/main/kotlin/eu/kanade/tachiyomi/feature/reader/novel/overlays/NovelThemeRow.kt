package eu.kanade.tachiyomi.feature.reader.novel.overlays

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.ui.components.TachiSwatch
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.core.ui.components.fadesAtEdges
import eu.kanade.tachiyomi.core.ui.components.tachiCard
import eu.kanade.tachiyomi.feature.reader.novel.R
import eu.kanade.tachiyomi.feature.reader.novel.components.appPaper
import eu.kanade.tachiyomi.feature.reader.novel.components.labelRes
import eu.kanade.tachiyomi.feature.reader.novel.components.paper
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderSettings
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderTheme

// The seven papers fit a 360 dp phone, a little smaller than elsewhere. On anything narrower they scroll.
private val MinCell = 42.dp
private val SwatchGap = 4.dp

/** The papers side by side, each named by a tooltip on a long press. */
@Composable
internal fun NovelThemeRow(
    settings: NovelReaderSettings,
    onChange: (NovelReaderSettings) -> Unit,
) {
    val spacing = LocalTachiSpacing.current
    val scroll = rememberScrollState()
    val app = appPaper()

    BoxWithConstraints(
        modifier =
            Modifier
                .fillMaxWidth()
                .tachiCard()
                .padding(spacing.small),
    ) {
        val cell = (maxWidth / NovelReaderTheme.entries.size).coerceAtLeast(MinCell)
        val isFitting = MinCell * NovelReaderTheme.entries.size <= maxWidth

        Row(
            modifier =
                Modifier
                    .then(if (isFitting) Modifier else Modifier.fadesAtEdges(scroll).horizontalScroll(scroll))
                    .selectableGroup(),
        ) {
            for (theme in NovelReaderTheme.entries) {
                val name = stringResource(theme.labelRes())
                val paper = settings.copy(theme = theme).paper(app)

                Box(
                    modifier = if (isFitting) Modifier.weight(1f) else Modifier.width(cell),
                    contentAlignment = Alignment.Center,
                ) {
                    TachiTooltip(label = name) {
                        TachiSwatch(
                            color = paper.background,
                            label = stringResource(R.string.novel_reader_theme, name),
                            isSelected = settings.theme == theme,
                            onClick = { onChange(settings.copy(theme = theme)) },
                            modifier = Modifier.sizeIn(maxWidth = cell - SwatchGap, maxHeight = cell - SwatchGap),
                        ) {
                            PaperSample(color = paper.text)
                        }
                    }
                }
            }
        }
    }
}

/** Two letters in the [color] of a paper's text. */
@Composable
internal fun PaperSample(color: Color) {
    Text(
        text = stringResource(R.string.novel_reader_theme_sample),
        color = color,
        style = MaterialTheme.typography.titleMedium,
        softWrap = false,
        maxLines = 1,
    )
}
