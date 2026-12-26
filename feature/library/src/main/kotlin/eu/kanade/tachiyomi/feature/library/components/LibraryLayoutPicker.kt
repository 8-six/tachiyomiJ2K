// The small pages it draws keep their proportions at every density.
@file:Suppress("ktlint:tachi:fixed-gap")

package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.feature.library.state.LibraryLayout

private const val PREVIEW_ASPECT = 0.8f
private val PreviewCorner = 16.dp
private val PreviewInset = 10.dp
private val PreviewGap = 6.dp
private val CheckSize = 22.dp
private val OptionGap = 8.dp
private const val LAYOUT_LABEL_LINES = 1
private const val COVER_ALPHA = 0.35f
private const val BAR_ALPHA = 0.6f
private const val GRID_ROWS = 2
private const val GRID_COLUMNS = 2
private const val LIST_ROWS = 4

/**
 * The layout as a row of small previews, each drawn as the library will look, with the picked one
 * framed and checked, in the way of a theme picker.
 */
@Composable
internal fun LibraryLayoutPicker(
    selected: LibraryLayout,
    onSelect: (LibraryLayout) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .selectableGroup()
                .padding(horizontal = TachiTokens.ListHorizontalMargin, vertical = PreviewGap),
        horizontalArrangement = Arrangement.spacedBy(OptionGap),
    ) {
        LibraryLayout.entries.forEach { layout ->
            LayoutOption(
                layout = layout,
                isSelected = layout == selected,
                onClick = { onSelect(layout) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun LayoutOption(
    layout: LibraryLayout,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val borderWidth by animateDpAsState(
        targetValue = if (isSelected) 3.dp else 1.dp,
        animationSpec = motion.fastSpatialSpec(),
        label = "layout frame width",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) colors.primary else colors.outlineVariant,
        animationSpec = motion.fastEffectsSpec(),
        label = "layout frame color",
    )
    val shape = RoundedCornerShape(PreviewCorner)

    Column(
        modifier =
            modifier
                .clip(shape)
                .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PreviewGap),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(PREVIEW_ASPECT)
                    .clip(shape)
                    .background(colors.surfaceContainerHighest)
                    .border(BorderStroke(borderWidth, borderColor), shape),
        ) {
            Box(modifier = Modifier.fillMaxSize().padding(PreviewInset)) { LayoutPreview(layout) }

            SelectedCheck(isSelected = isSelected, modifier = Modifier.align(Alignment.TopEnd).padding(PreviewGap))
        }

        Text(
            text = stringResource(layout.labelRes()),
            style = MaterialTheme.typography.labelMedium,
            color = if (isSelected) colors.primary else colors.onSurface,
            textAlign = TextAlign.Center,
            maxLines = LAYOUT_LABEL_LINES,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(bottom = PreviewGap),
        )
    }
}

@Composable
private fun SelectedCheck(
    isSelected: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme

    AnimatedVisibility(
        visible = isSelected,
        modifier = modifier,
        enter = scaleIn(motion.fastSpatialSpec()) + fadeIn(motion.fastEffectsSpec()),
        exit = scaleOut(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
    ) {
        Box(
            modifier = Modifier.size(CheckSize).background(colors.primary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = colors.onPrimary,
                modifier = Modifier.size(CheckSize - 6.dp),
            )
        }
    }
}

@Composable
private fun LayoutPreview(layout: LibraryLayout) {
    if (layout == LibraryLayout.LIST) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(PreviewGap)) {
            repeat(LIST_ROWS) {
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(PreviewGap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PreviewCover(modifier = Modifier.width(14.dp).fillMaxHeight())
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        PreviewBar(modifier = Modifier.width(36.dp))
                        PreviewBar(modifier = Modifier.width(22.dp))
                    }
                }
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(PreviewGap)) {
            repeat(GRID_ROWS) {
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(PreviewGap),
                ) {
                    repeat(GRID_COLUMNS) { GridCell(layout = layout, modifier = Modifier.weight(1f).fillMaxHeight()) }
                }
            }
        }
    }
}

// The title sits over the cover in the compact grid and under it in the comfortable one.
@Composable
private fun GridCell(
    layout: LibraryLayout,
    modifier: Modifier = Modifier,
) {
    when (layout) {
        LibraryLayout.COMPACT_GRID -> {
            Box(modifier = modifier) {
                PreviewCover(modifier = Modifier.fillMaxSize())
                PreviewBar(modifier = Modifier.align(Alignment.BottomStart).padding(4.dp).width(20.dp))
            }
        }

        LibraryLayout.COMFORTABLE_GRID -> {
            Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                PreviewCover(modifier = Modifier.weight(1f).fillMaxWidth())
                PreviewBar(modifier = Modifier.width(24.dp))
            }
        }

        LibraryLayout.LIST, LibraryLayout.COVER_ONLY_GRID -> {
            PreviewCover(modifier = modifier)
        }
    }
}

@Composable
private fun PreviewCover(modifier: Modifier = Modifier) {
    Box(
        modifier =
            modifier.background(
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = COVER_ALPHA),
                RoundedCornerShape(4.dp),
            ),
    )
}

@Composable
private fun PreviewBar(modifier: Modifier = Modifier) {
    Box(
        modifier =
            modifier
                .height(5.dp)
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = BAR_ALPHA), CircleShape),
    )
}
