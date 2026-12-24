package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.novel.highlight.NovelHighlightColor
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.feature.reader.novel.R

private val SWATCH_SIZE = 24.dp

/** The tools for selected text: copy, a highlight in one of the four colors, a note, and closing the selection. */
@Composable
internal fun NovelSelectionBar(
    onCopy: () -> Unit,
    onHighlight: (NovelHighlightColor) -> Unit,
    onNote: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        shadowElevation = 3.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = spacing.extraSmall),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TachiTooltip(label = stringResource(R.string.novel_reader_copy)) {
                IconButton(onClick = onCopy) {
                    Icon(
                        painter = painterResource(R.drawable.ic_novel_copy_24dp),
                        contentDescription = stringResource(R.string.novel_reader_copy),
                    )
                }
            }

            NovelHighlightColor.entries.forEach { color ->
                ColorSwatch(color = color, isSelected = false, onClick = { onHighlight(color) })
            }

            TachiIconButton(
                icon = Icons.Filled.Edit,
                contentDescription = stringResource(R.string.novel_reader_add_note),
                onClick = onNote,
            )
            TachiIconButton(
                icon = Icons.Filled.Close,
                contentDescription = stringResource(R.string.novel_reader_cancel),
                onClick = onDismiss,
            )
        }
    }
}

/** A 48dp button around a round swatch of [color]; a ring marks the chosen one. */
@Composable
internal fun ColorSwatch(
    color: NovelHighlightColor,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ring = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent

    TachiTooltip(label = stringResource(color.labelRes), modifier = modifier) {
        IconButton(onClick = onClick) {
            Box(
                modifier =
                    Modifier
                        .size(SWATCH_SIZE + 6.dp)
                        .background(color = ring, shape = CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_novel_swatch_24dp),
                    contentDescription = stringResource(color.labelRes),
                    tint = Color(color.argb),
                    modifier = Modifier.size(SWATCH_SIZE),
                )
            }
        }
    }
}
