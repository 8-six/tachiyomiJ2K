package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.FloatingToolbarScrollBehavior
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.feature.library.R

/**
 * The J2K category hopper: previous section, a menu of every section and next section, on a
 * floating toolbar in the primary color.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun LibraryCategoryHopper(
    sections: LibraryHopperSections,
    actions: LibraryHopperActions,
    modifier: Modifier = Modifier,
    scrollBehavior: FloatingToolbarScrollBehavior? = null,
) {
    val colors = MaterialTheme.colorScheme

    HorizontalFloatingToolbar(
        expanded = true,
        modifier = modifier,
        colors =
            FloatingToolbarDefaults.vibrantFloatingToolbarColors(
                toolbarContainerColor = colors.primary,
                toolbarContentColor = colors.onPrimary,
                fabContainerColor = colors.primaryContainer,
                fabContentColor = colors.onPrimaryContainer,
            ),
        scrollBehavior = scrollBehavior,
    ) {
        HopperButton(
            icon = Icons.Default.KeyboardArrowUp,
            description = stringResource(R.string.library_previous_category),
            isEnabled = sections.isPreviousEnabled,
            onClick = actions.onPrevious,
            onLongClick = actions.onPreviousLongPress,
            longClickLabel = stringResource(R.string.library_hopper_to_start),
        )

        CategoryMenu(sections = sections, onJump = actions.onJump, onLongPress = actions.onCenterLongPress)

        HopperButton(
            icon = Icons.Default.KeyboardArrowDown,
            description = stringResource(R.string.library_next_category),
            isEnabled = sections.isNextEnabled,
            onClick = actions.onNext,
            onLongClick = actions.onNextLongPress,
            longClickLabel = stringResource(R.string.library_hopper_to_end),
        )
    }
}

// A tap steps one category; a long press goes to the very start or end, as in J2K.
@Suppress("LongParameterList") // The icon, its two actions and their labels are separate inputs.
@Composable
private fun HopperButton(
    icon: ImageVector,
    description: String,
    isEnabled: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    longClickLabel: String,
) {
    Box(
        modifier =
            Modifier
                .size(TachiTokens.TouchTarget)
                .clip(CircleShape)
                .combinedClickable(
                    enabled = isEnabled,
                    role = Role.Button,
                    onClick = onClick,
                    onLongClickLabel = longClickLabel,
                    onLongClick = onLongClick,
                ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = LocalContentColor.current.copy(alpha = if (isEnabled) 1f else DISABLED_ALPHA),
        )
    }
}

private const val DISABLED_ALPHA = 0.38f

@Composable
private fun CategoryMenu(
    sections: LibraryHopperSections,
    onJump: (Int) -> Unit,
    onLongPress: () -> Unit,
) {
    var isExpanded by remember { mutableStateOf(false) }

    Box {
        // A tap lists the categories; a long press runs the action chosen in the display options.
        Box(
            modifier =
                Modifier
                    .size(TachiTokens.TouchTarget)
                    .clip(CircleShape)
                    .combinedClickable(
                        role = Role.Button,
                        onClick = { isExpanded = true },
                        onLongClickLabel = stringResource(R.string.library_hopper_action),
                        onLongClick = onLongPress,
                    ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_label_outline_24dp),
                contentDescription = stringResource(R.string.library_categories),
            )
        }

        TachiDropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            sections.titles.forEachIndexed { index, title ->
                TachiMenuItem(
                    modifier = Modifier.semantics { selected = index == sections.current },
                    text = { Text(sections.counts.getOrNull(index)?.let { count -> "$title ($count)" } ?: title) },
                    trailingIcon = {
                        if (index == sections.current) Icon(Icons.Default.Check, contentDescription = null)
                    },
                    onClick = {
                        isExpanded = false
                        onJump(index)
                    },
                )
            }
        }
    }
}
