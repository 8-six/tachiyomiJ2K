package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.painter.Painter

/** One cell of [ConnectedActions]; [description] says it whole where [label] had to be a single word. */
@Immutable
internal data class ConnectedAction(
    val icon: Painter,
    val label: String,
    val description: String = label,
    /** Whether what it opens is on screen. */
    val isActive: Boolean = false,
    val isEnabled: Boolean = true,
    /** Shows a spinner in the icon's place. */
    val isLoading: Boolean = false,
    val onClick: () -> Unit,
)
