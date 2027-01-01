package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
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
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.R

/**
 * The [actions] on the picks as one row of named buttons at the bottom of the page, and "More" with the rest. Keep
 * their number while the picks change: an action gives way to another in its cell, so each stays under the thumb. How
 * many are picked shows in [TachiSelectionTopBar]. [system] is the system's own navigation, which the buttons stay
 * above even where the page counts it as taken by the app's bar.
 */
@Suppress("UnstableCollections") // The buttons are built with the picks they act on.
@Composable
fun TachiSelectionActions(
    actions: List<ConnectedAction>,
    modifier: Modifier = Modifier,
    system: WindowInsets = WindowInsets.navigationBars,
    /** What "More" opens. */
    menu: @Composable (isOpen: Boolean, onDismiss: () -> Unit) -> Unit,
) {
    var isMenuOpen by remember { mutableStateOf(false) }

    NavigationBarStripEffect()

    Surface(color = MaterialTheme.colorScheme.surfaceContainer, modifier = modifier.fillMaxWidth()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .windowInsetsPadding(ScaffoldDefaults.contentWindowInsets.only(WindowInsetsSides.Horizontal))
                    .padding(bottom = system.asPaddingValues().calculateBottomPadding())
                    .padding(scaled(FloatingPanelPadding)),
        ) {
            ConnectedActions(
                actions =
                    actions +
                        ConnectedAction(
                            icon = rememberVectorPainter(Icons.Filled.MoreVert),
                            label = stringResource(R.string.ui_more),
                            description = stringResource(R.string.ui_more_options),
                            isActive = isMenuOpen,
                            menu = { menu(isMenuOpen) { isMenuOpen = false } },
                            onClick = { isMenuOpen = true },
                        ),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.widthIn(max = FloatingPanelMaxWidth),
            )
        }
    }
}
