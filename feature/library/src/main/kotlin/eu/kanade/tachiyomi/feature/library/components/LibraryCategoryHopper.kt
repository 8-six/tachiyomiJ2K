package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.FloatingToolbarScrollBehavior
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.feature.library.R

/**
 * The J2K category hopper: previous section, a menu of every section and next section, on a
 * floating toolbar in the primary color.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun LibraryCategoryHopper(
    sections: LibraryHopperSections,
    onJump: (Int) -> Unit,
    modifier: Modifier = Modifier,
    scrollBehavior: FloatingToolbarScrollBehavior? = null,
    onLongPress: () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val current = sections.current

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
        IconButton(onClick = { onJump(current - 1) }, enabled = current > 0) {
            Icon(Icons.Default.KeyboardArrowUp, contentDescription = stringResource(R.string.library_previous_category))
        }

        CategoryMenu(sections = sections, onJump = onJump, onLongPress = onLongPress)

        IconButton(onClick = { onJump(current + 1) }, enabled = current < sections.titles.lastIndex) {
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = stringResource(R.string.library_next_category))
        }
    }
}

@Composable
private fun CategoryMenu(
    sections: LibraryHopperSections,
    onJump: (Int) -> Unit,
    onLongPress: () -> Unit,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }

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
                        onLongClick = onLongPress,
                    ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_label_outline_24dp),
                contentDescription = stringResource(R.string.library_categories),
            )
        }

        DropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            sections.titles.forEachIndexed { index, title ->
                DropdownMenuItem(
                    text = { Text(title) },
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
