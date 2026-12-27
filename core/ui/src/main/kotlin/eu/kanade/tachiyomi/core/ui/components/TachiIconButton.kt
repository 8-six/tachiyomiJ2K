package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.vector.ImageVector
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens

/**
 * The app's icon button. It names itself from [contentDescription] on a long press. A [tint] is for the actions that
 * repeat on every row, which stand back behind the row's text.
 */
@Suppress("LongParameterList") // The parts of Material's button that screens change.
@Composable
fun TachiIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = Color.Unspecified,
) {
    val button = @Composable {
        IconButton(
            onClick = onClick,
            modifier = Modifier.size(LocalTachiSpacing.current.control),
            enabled = enabled,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint.takeOrElse { LocalContentColor.current },
                modifier = Modifier.size(TachiTokens.Icon),
            )
        }
    }

    if (contentDescription == null) {
        Box(modifier = modifier, propagateMinConstraints = true) { button() }
    } else {
        TachiTooltip(label = contentDescription, modifier = modifier, content = button)
    }
}

/**
 * The app's icon button around a [content] of its own, such as a drawable or a badge. It has no name to show, so wrap
 * it in a [TachiTooltip] when the content does not say what it does.
 */
@Suppress("LongParameterList") // The parts of Material's button that screens change.
@Composable
fun TachiIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: IconButtonColors = IconButtonDefaults.iconButtonColors(),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.size(LocalTachiSpacing.current.control),
        enabled = enabled,
        colors = colors,
        interactionSource = interactionSource,
        content = content,
    )
}

/** The app's icon button on a tonal ground. */
@NonRestartableComposable
@Composable
fun TachiTonalIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    FilledTonalIconButton(
        onClick = onClick,
        modifier = modifier.size(LocalTachiSpacing.current.control),
        enabled = enabled,
        content = content,
    )
}
