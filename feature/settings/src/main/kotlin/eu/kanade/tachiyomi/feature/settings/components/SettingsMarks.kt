package eu.kanade.tachiyomi.feature.settings.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState

/**
 * What rows need to mark a changed setting and flash the one a search opened. [onRestore] takes a
 * [eu.kanade.tachiyomi.feature.settings.state.SettingsItem.key].
 */
@Immutable
internal data class SettingsMarks(
    val modifiedKeys: Set<String> = emptySet(),
    val highlightKey: String? = null,
    val onRestore: (String) -> Unit = {},
)

@Composable
internal fun rememberSettingsMarks(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    highlightKey: String?,
): SettingsMarks =
    remember(state.modifiedKeys, highlightKey, onEvent) {
        SettingsMarks(
            modifiedKeys = state.modifiedKeys,
            highlightKey = highlightKey,
            onRestore = { key -> onEvent(SettingsEvent.RestoreDefault(key)) },
        )
    }
