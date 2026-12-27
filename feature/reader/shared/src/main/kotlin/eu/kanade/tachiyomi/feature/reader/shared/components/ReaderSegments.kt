package eu.kanade.tachiyomi.feature.reader.shared.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.core.ui.components.tachiCardColor

/** How thick the reader's bars are. Their parts stand [ReaderSegmentGap] apart, as the rows of a card do. */
val ReaderSegmentSize = 52.dp
val ReaderSegmentGap = 2.dp

private const val DISABLED_ALPHA = 0.38f

/** The shape of one part of a bar of the reader: round at the ends of the bar and nearly square between two parts. */
@Composable
@ReadOnlyComposable
fun readerSegmentShape(
    isFirst: Boolean,
    isLast: Boolean,
    isVertical: Boolean = false,
): CornerBasedShape {
    val end = MaterialTheme.shapes.extraLarge.topStart
    val inner = MaterialTheme.shapes.small.topStart
    val first = if (isFirst) end else inner
    val last = if (isLast) end else inner

    return MaterialTheme.shapes.small.copy(
        topStart = first,
        topEnd = if (isVertical) first else last,
        bottomEnd = last,
        bottomStart = if (isVertical) last else first,
    )
}

/** An icon that fills its part of a bar, named by a tooltip on a long press. */
@Suppress("LongParameterList") // The parts of an icon button, with the shape of its part.
@Composable
internal fun ReaderSegmentButton(
    painter: Painter,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconModifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    shape: Shape = RectangleShape,
) {
    TachiTooltip(label = label) {
        Surface(
            onClick = onClick,
            modifier = modifier.semantics { role = Role.Button },
            enabled = isEnabled,
            shape = shape,
            color = tachiCardColor(),
            contentColor = segmentContentColor(isEnabled),
        ) {
            SegmentFace { Icon(painter = painter, contentDescription = label, modifier = iconModifier) }
        }
    }
}

/** A [ReaderSegmentButton] that stays on, in the accent's soft color. */
@Composable
internal fun ReaderSegmentToggle(
    painter: Painter,
    label: String,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme

    TachiTooltip(label = label) {
        Surface(
            checked = isChecked,
            onCheckedChange = onCheckedChange,
            modifier = modifier.semantics { role = Role.Switch },
            shape = RectangleShape,
            color = if (isChecked) colors.secondaryContainer else tachiCardColor(),
            contentColor = if (isChecked) colors.onSecondaryContainer else colors.onSurfaceVariant,
        ) {
            SegmentFace { Icon(painter = painter, contentDescription = label) }
        }
    }
}

@Composable
private fun SegmentFace(icon: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { icon() }
}

@Composable
@ReadOnlyComposable
private fun segmentContentColor(isEnabled: Boolean): Color =
    MaterialTheme.colorScheme.run { if (isEnabled) onSurfaceVariant else onSurface.copy(alpha = DISABLED_ALPHA) }
