package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TooltipState
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Names an icon-only button on a long press, as the Material guidelines ask of every one of them. [label] is the
 * button's content description. Give the alignment and the weight in [modifier], not in the button: this is the node
 * the parent lays out. A button whose own long press does something turns [isEnabled] off.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TachiTooltip(
    label: String,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    // TooltipBox does not hand its own modifier to the outer layout, so a box takes the caller's.
    Box(modifier = modifier, propagateMinConstraints = true) {
        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
            tooltip = { PlainTooltip { Text(label) } },
            state = rememberTooltipState(),
            enableUserInput = isEnabled,
            content = content,
        )
    }
}

/** A tip the screen shows by itself through [state], which no press or hover brings up. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TachiTip(
    label: String,
    state: TooltipState,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    // As above: the box takes the caller's modifier, the row's weight among them.
    Box(modifier = modifier) {
        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
            tooltip = { PlainTooltip { Text(label) } },
            state = state,
            focusable = false,
            enableUserInput = false,
            content = content,
        )
    }
}
