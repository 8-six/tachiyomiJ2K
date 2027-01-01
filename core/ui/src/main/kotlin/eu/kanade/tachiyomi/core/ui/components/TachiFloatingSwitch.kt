package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled

private val BarPadding = 6.dp
private val BarElevation = 3.dp
private val LabelGap = 8.dp

/** One side of a [TachiFloatingSwitch]. */
@Immutable
data class TachiSwitchOption(
    val label: String,
    val icon: Painter,
    val tag: String,
)

/**
 * A bar that floats over a page's end and switches between the lists the page can show. The mark slides from one
 * option to the other. With no [selectedIndex] the page shows something else, such as a search, and nothing is marked.
 */
@Suppress("UnstableCollections") // Lists are allowlisted as stable in config/compose-stability.conf.
@Composable
fun TachiFloatingSwitch(
    options: List<TachiSwitchOption>,
    selectedIndex: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val places = remember { mutableStateMapOf<Int, Rect>() }

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = BarElevation,
    ) {
        Box(modifier = Modifier.padding(scaled(BarPadding))) {
            Row(modifier = Modifier.slidingMark(selectedIndex?.let(places::get)).selectableGroup()) {
                options.forEachIndexed { index, option ->
                    SwitchOption(
                        option = option,
                        isSelected = index == selectedIndex,
                        onClick = { onSelect(index) },
                        modifier = Modifier.onPlaced { place -> places[index] = place.boundsInParent() },
                    )
                }
            }
        }
    }
}

// The mark stands at once under the first option placed, and slides from there.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Modifier.slidingMark(target: Rect?): Modifier {
    val isReduced = LocalReduceMotion.current
    val motion = MaterialTheme.motionScheme
    val color = MaterialTheme.colorScheme.primary
    // Where it fades out while nothing is marked.
    var last by remember { mutableStateOf(target) }

    if (target != null) last = target

    val place = last ?: return this
    val slide: AnimationSpec<Float> = if (isReduced) snap() else motion.fastSpatialSpec()
    val left by animateFloatAsState(targetValue = place.left, animationSpec = slide, label = "mark left")
    val right by animateFloatAsState(targetValue = place.right, animationSpec = slide, label = "mark right")
    val strength by animateFloatAsState(
        targetValue = if (target == null) 0f else 1f,
        animationSpec = motion.fastEffectsSpec(),
        label = "mark strength",
    )

    return drawBehind {
        drawRoundRect(
            color = color,
            topLeft = Offset(x = left, y = place.top),
            size = Size(width = (right - left).coerceAtLeast(0f), height = place.height),
            cornerRadius = CornerRadius(place.height / 2),
            alpha = strength.coerceIn(minimumValue = 0f, maximumValue = 1f),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RowScope.SwitchOption(
    option: TachiSwitchOption,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val color by animateColorAsState(
        targetValue =
            if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "option color",
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                // A long name shortens instead of pushing the other out at a large font size.
                .weight(weight = 1f, fill = false)
                .clip(CircleShape)
                .selectable(selected = isSelected, role = Role.Tab, onClick = onClick)
                .testTag(option.tag)
                .heightIn(min = TachiTokens.TouchTarget)
                .padding(horizontal = LocalTachiSpacing.current.medium),
    ) {
        Icon(
            painter = option.icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(TachiTokens.Icon),
        )
        Text(
            text = option.label,
            color = color,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = scaled(LabelGap)),
        )
    }
}
