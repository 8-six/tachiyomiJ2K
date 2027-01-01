package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.painter.Painter

/** One cell of [ConnectedActions]; [description] says it whole where [label] had to be a single word. */
@Immutable
data class ConnectedAction(
    val icon: Painter,
    val label: String,
    val description: String = label,
    /** Whether what it opens is on screen. */
    val isActive: Boolean = false,
    val isEnabled: Boolean = true,
    /** Shows a spinner in the icon's place. */
    val isLoading: Boolean = false,
    /** What it opens, over its cell. */
    val menu: @Composable () -> Unit = {},
    val onClick: () -> Unit,
)
