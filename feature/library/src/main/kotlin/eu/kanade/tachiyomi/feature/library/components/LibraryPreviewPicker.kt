// The small pages it draws keep their proportions at every density and corner setting.
@file:Suppress("ktlint:tachi:fixed-gap", "ktlint:tachi:fixed-shape")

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiSelectionMark
import eu.kanade.tachiyomi.feature.library.state.LibraryLayout

private const val PREVIEW_ASPECT = 0.8f
private val PreviewCorner = 16.dp
private val PreviewInset = 10.dp
private val PreviewGap = 6.dp
private val PreviewSpacing = 8.dp

/** One choice of [LibraryPreviewPicker]: its name and a small drawing of what it does. */
@Immutable
internal data class PreviewOption(
    val label: String,
    val preview: @Composable () -> Unit,
)

private val LabelMinSize = 9.sp

/** A choice as a row of small pages, each drawn as the library will look, with the picked one framed and checked. */
@Suppress("UnstableCollections") // The options are built with the page of the panel that shows them.
@Composable
internal fun LibraryPreviewPicker(
    options: List<PreviewOption>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .selectableGroup()
                .padding(horizontal = TachiTokens.ListHorizontalMargin, vertical = PreviewGap),
        horizontalArrangement = Arrangement.spacedBy(PreviewSpacing),
    ) {
        options.forEachIndexed { index, option ->
            PreviewCard(
                option = option,
                isSelected = index == selected,
                onClick = { onSelect(index) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** The formats of the library as small pages. */
@Composable
internal fun LibraryFormatPicker(
    selected: LibraryLayout,
    onSelect: (LibraryLayout) -> Unit,
    modifier: Modifier = Modifier,
) {
    LibraryPreviewPicker(
        options =
            LibraryFormats.map { format ->
                PreviewOption(label = stringResource(format.label)) { FormatPreview(format) }
            },
        selected = LibraryFormats.indexOf(selected),
        onSelect = { index -> onSelect(LibraryFormats[index]) },
        modifier = modifier,
    )
}

@Composable
private fun PreviewCard(
    option: PreviewOption,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val borderWidth by animateDpAsState(
        targetValue = if (isSelected) 3.dp else 1.dp,
        animationSpec = motion.fastSpatialSpec(),
        label = "preview frame width",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) colors.primary else colors.outlineVariant,
        animationSpec = motion.fastEffectsSpec(),
        label = "preview frame color",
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
            Box(modifier = Modifier.fillMaxSize().padding(PreviewInset)) { option.preview() }

            SelectedCheck(isSelected = isSelected, modifier = Modifier.align(Alignment.TopEnd).padding(PreviewGap))
        }

        Text(
            text = option.label,
            style = MaterialTheme.typography.labelMedium,
            color = if (isSelected) colors.primary else colors.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            autoSize =
                TextAutoSize.StepBased(
                    minFontSize = LabelMinSize,
                    maxFontSize = MaterialTheme.typography.labelMedium.fontSize,
                ),
            modifier = Modifier.padding(bottom = PreviewGap),
        )
    }
}

@Composable
private fun SelectedCheck(
    isSelected: Boolean,
    modifier: Modifier = Modifier,
) {
    val motion = MaterialTheme.motionScheme

    AnimatedVisibility(
        visible = isSelected,
        modifier = modifier,
        enter = scaleIn(motion.fastSpatialSpec()) + fadeIn(motion.fastEffectsSpec()),
        exit = scaleOut(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
    ) {
        TachiSelectionMark()
    }
}
