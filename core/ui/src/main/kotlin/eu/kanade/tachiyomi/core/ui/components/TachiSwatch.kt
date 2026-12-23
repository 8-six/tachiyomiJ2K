package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.NovelPapers
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens

private val SelectedBorder = 3.dp
private val SwatchBorder = 1.dp

/** A color to pick, checked while it is the picked one. */
@Suppress("LongParameterList") // The parameters of a selectable control plus its color.
@Composable
fun TachiColorSwatch(
    color: Color,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiSwatch(color = color, label = label, isSelected = isSelected, onClick = onClick, modifier = modifier) {
        if (isSelected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = NovelPapers.textFor(color),
            )
        }
    }
}

/** A round 48 dp color choice named [label] for a screen reader, with [content] drawn on the color. */
@Suppress("LongParameterList") // The parameters of a selectable control plus its color and content.
@Composable
fun TachiSwatch(
    color: Color,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val border =
        if (isSelected) {
            Modifier.border(SelectedBorder, MaterialTheme.colorScheme.primary, CircleShape)
        } else {
            Modifier.border(SwatchBorder, MaterialTheme.colorScheme.outlineVariant, CircleShape)
        }

    Box(
        modifier =
            modifier
                .size(TachiTokens.TouchTarget)
                .clip(CircleShape)
                .background(color)
                .then(border)
                .selectable(selected = isSelected, onClick = onClick, role = Role.RadioButton)
                .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
