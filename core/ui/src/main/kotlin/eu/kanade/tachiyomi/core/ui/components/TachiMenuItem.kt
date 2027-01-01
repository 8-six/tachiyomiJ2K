package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled

private val EntryInset = 6.dp

/**
 * An entry of the app's menus, at the height of a touch target and with J2K's text size. Every entry keeps the room
 * around the tinted block that [isSelected] gives it, so the icons and the texts of a menu stay in one line.
 */
@Suppress("LongParameterList") // The slots of Material's entry that the menus use.
@NonRestartableComposable
@Composable
fun TachiMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
    isSelected: Boolean = false,
    contentPadding: PaddingValues = MenuDefaults.DropdownMenuItemContentPadding,
) {
    DropdownMenuItem(
        text = { ProvideTextStyle(value = MaterialTheme.typography.bodyLarge, content = text) },
        onClick = onClick,
        modifier = modifier.menuBlock(isSelected),
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        enabled = enabled,
        contentPadding = contentPadding.withoutSides(scaled(EntryInset)),
    )
}

@Composable
private fun Modifier.menuBlock(isSelected: Boolean): Modifier {
    val block = padding(horizontal = scaled(EntryInset)).clip(MaterialTheme.shapes.medium)

    return if (isSelected) {
        semantics { selected = true }.then(block).background(MaterialTheme.colorScheme.secondaryContainer)
    } else {
        block
    }
}

// The block of an entry already stands [inset] in.
@Composable
@ReadOnlyComposable
private fun PaddingValues.withoutSides(inset: Dp): PaddingValues {
    val direction = LocalLayoutDirection.current

    return PaddingValues(
        start = (calculateStartPadding(direction) - inset).coerceAtLeast(0.dp),
        top = calculateTopPadding(),
        end = (calculateEndPadding(direction) - inset).coerceAtLeast(0.dp),
        bottom = calculateBottomPadding(),
    )
}
