// The small pages it draws keep their proportions at every density and corner setting.
@file:Suppress("ktlint:tachi:fixed-gap", "ktlint:tachi:fixed-shape")

package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens

private const val PREVIEW_ASPECT = 0.8f
private val PreviewCorner = 16.dp
private val PreviewInset = 10.dp
private val PreviewGap = 6.dp
private val PreviewSpacing = 8.dp

private val LabelMinSize = 9.sp

/** The formats of the library as a row of small pages, with the picked one framed in color. */
@Composable
internal fun LibraryFormatPicker(
    selected: LibraryFormat,
    onSelect: (LibraryFormat) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .selectableGroup()
                .padding(horizontal = TachiTokens.ListHorizontalMargin),
        horizontalArrangement = Arrangement.spacedBy(PreviewSpacing),
    ) {
        LibraryFormat.entries.forEach { format ->
            PreviewCard(
                label = stringResource(format.label),
                isSelected = format == selected,
                onClick = { onSelect(format) },
                modifier = Modifier.weight(1f),
            ) { FormatPreview(format = format) }
        }
    }
}

@Composable
private fun PreviewCard(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    preview: @Composable () -> Unit,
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
                    .border(BorderStroke(borderWidth, borderColor), shape)
                    .padding(PreviewInset),
        ) {
            preview()
        }

        Text(
            text = label,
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
