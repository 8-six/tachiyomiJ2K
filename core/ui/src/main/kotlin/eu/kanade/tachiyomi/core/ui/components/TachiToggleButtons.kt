package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.OutlinedToggleButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonColors
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.ui.Modifier

/** The app's icon button that stays on or off, such as a pin. */
@NonRestartableComposable
@Composable
fun TachiIconToggleButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    IconToggleButton(checked = checked, onCheckedChange = onCheckedChange, modifier = modifier, content = content)
}

/** The app's button that stays on or off. */
@Suppress("LongParameterList") // The parts of Material's button that screens change.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TachiToggleButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    shapes: ToggleButtonShapes,
    modifier: Modifier = Modifier,
    colors: ToggleButtonColors = ToggleButtonDefaults.colors(),
    content: @Composable RowScope.() -> Unit,
) {
    ToggleButton(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        shapes = shapes,
        colors = colors,
        content = content,
    )
}

/** The app's outlined button that stays on or off, such as a filter in a connected group. */
@NonRestartableComposable
@Suppress("LongParameterList") // The parts of Material's button that screens change.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TachiOutlinedToggleButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    shapes: ToggleButtonShapes,
    colors: ToggleButtonColors,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    OutlinedToggleButton(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        shapes = shapes,
        colors = colors,
        contentPadding = contentPadding,
        content = content,
    )
}
