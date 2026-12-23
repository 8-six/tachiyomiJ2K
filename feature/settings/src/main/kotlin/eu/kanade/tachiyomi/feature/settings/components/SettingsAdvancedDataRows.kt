package eu.kanade.tachiyomi.feature.settings.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import eu.kanade.tachiyomi.feature.settings.state.LibraryRefreshTarget
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedItems

/** J2K's data rows of Settings > Advanced: Clear database and the library refreshes. */
@Composable
internal fun SettingsAdvancedDataRows(
    onEvent: (SettingsAdvancedEvent) -> Unit,
    highlightKey: String? = null,
) {
    val marks = remember(highlightKey) { SettingsMarks(highlightKey = highlightKey) }

    SettingsActionRow(
        item = SettingsAdvancedItems.clearDatabase,
        onClick = { onEvent(SettingsAdvancedEvent.ClearDatabaseOpened) },
        marks = marks,
    )
    SettingsActionRow(
        item = SettingsAdvancedItems.refreshCovers,
        onClick = { onEvent(SettingsAdvancedEvent.LibraryRefreshRequested(LibraryRefreshTarget.COVERS)) },
        marks = marks,
    )
    SettingsActionRow(
        item = SettingsAdvancedItems.refreshMetadata,
        onClick = { onEvent(SettingsAdvancedEvent.LibraryRefreshRequested(LibraryRefreshTarget.METADATA)) },
        marks = marks,
    )
    SettingsActionRow(
        item = SettingsAdvancedItems.refreshTracking,
        onClick = { onEvent(SettingsAdvancedEvent.LibraryRefreshRequested(LibraryRefreshTarget.TRACKING)) },
        marks = marks,
    )
}
