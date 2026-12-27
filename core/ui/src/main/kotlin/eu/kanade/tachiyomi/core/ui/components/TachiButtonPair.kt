package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiAppearance
import eu.kanade.tachiyomi.core.designsystem.theme.scaled

private val PairHeight = 56.dp
private val PairOuterCorner = 28.dp
private val PairInnerCorner = 6.dp
private val PairGap = 2.dp
private val PairIcon = 20.dp
private const val DISABLED_ALPHA = 0.38f

/** One half of a [TachiButtonPair]. */
@Immutable
data class TachiPairButton(
    val label: String,
    val icon: Painter,
    val isEnabled: Boolean = true,
    val onClick: () -> Unit,
)

/** The two ways on from a screen or a sheet, joined at its bottom: the [main] one in `primary` at the end. */
@Composable
fun TachiButtonPair(
    other: TachiPairButton,
    main: TachiPairButton,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val corners = LocalTachiAppearance.current.corners
    val outer = PairOuterCorner * corners.scale
    val inner = PairInnerCorner * corners.scale

    Row(
        modifier = modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(PairGap),
    ) {
        PairHalf(
            button = other,
            color = colors.surfaceContainerHighest,
            shape =
                RoundedCornerShape(topStart = outer, topEnd = inner, bottomEnd = inner, bottomStart = outer),
            modifier = Modifier.weight(1f).fillMaxHeight(),
        )
        PairHalf(
            button = main,
            color = colors.primary,
            shape =
                RoundedCornerShape(topStart = inner, topEnd = outer, bottomEnd = outer, bottomStart = inner),
            modifier = Modifier.weight(1f).fillMaxHeight(),
        )
    }
}

@Composable
private fun PairHalf(
    button: TachiPairButton,
    color: Color,
    shape: Shape,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = button.onClick,
        enabled = button.isEnabled,
        shape = shape,
        color = color,
        modifier =
            modifier
                .heightIn(min = PairHeight)
                .alpha(if (button.isEnabled) 1f else DISABLED_ALPHA)
                .semantics { role = Role.Button },
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(scaled(8.dp), Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = scaled(12.dp), vertical = scaled(8.dp)),
        ) {
            Icon(painter = button.icon, contentDescription = null, modifier = Modifier.size(PairIcon))
            Text(
                text = button.label,
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(weight = 1f, fill = false),
            )
        }
    }
}
