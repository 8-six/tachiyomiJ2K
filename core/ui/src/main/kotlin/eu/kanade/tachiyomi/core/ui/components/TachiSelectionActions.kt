package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.R

private val MenuGap = 12.dp

/**
 * The [actions] on the picks as one row of named buttons at the bottom of the page, and "More" with the rest while
 * there is some. How many are picked shows in [TachiSelectionTopBar]. [system] is the system's own navigation, which
 * the buttons stay above even where the page counts it as taken by the app's bar.
 */
@Suppress("UnstableCollections") // The buttons are built with the picks they act on.
@Composable
fun TachiSelectionActions(
    actions: List<ConnectedAction>,
    modifier: Modifier = Modifier,
    system: WindowInsets = WindowInsets.navigationBars,
    /** The menu of the first of the [actions], over its end of the bar. */
    firstMenu: @Composable () -> Unit = {},
    /** What "More" opens, over its end of the bar; null leaves the button out. */
    menu: (@Composable (isOpen: Boolean, onDismiss: () -> Unit) -> Unit)? = null,
) {
    var isMenuOpen by remember { mutableStateOf(false) }

    Surface(color = MaterialTheme.colorScheme.surfaceContainer, modifier = modifier.fillMaxWidth()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .windowInsetsPadding(ScaffoldDefaults.contentWindowInsets.only(WindowInsetsSides.Horizontal))
                    .padding(bottom = system.asPaddingValues().calculateBottomPadding())
                    .padding(scaled(FloatingPanelPadding)),
        ) {
            Box(modifier = Modifier.widthIn(max = FloatingPanelMaxWidth)) {
                ConnectedActions(
                    actions = actions + listOfNotNull(menu?.let { moreAction(isMenuOpen) { isMenuOpen = true } }),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                )

                Box(modifier = Modifier.align(Alignment.TopStart).offset(y = -scaled(MenuGap))) { firstMenu() }
                // Clear of the bar, which has the color of the menu.
                Box(modifier = Modifier.align(Alignment.TopEnd).offset(y = -scaled(MenuGap))) {
                    menu?.invoke(isMenuOpen) { isMenuOpen = false }
                }
            }
        }
    }
}

@Composable
private fun moreAction(
    isOpen: Boolean,
    onClick: () -> Unit,
): ConnectedAction =
    ConnectedAction(
        icon = rememberVectorPainter(Icons.Filled.MoreVert),
        label = stringResource(R.string.ui_more),
        description = stringResource(R.string.ui_more_options),
        isActive = isOpen,
        onClick = onClick,
    )
