package eu.kanade.tachiyomi.feature.settings.state

import androidx.compose.runtime.Immutable

@Immutable
data class DebugInfoUiState(
    /** Null until the app has read it. */
    val info: DebugInfo? = null,
)
