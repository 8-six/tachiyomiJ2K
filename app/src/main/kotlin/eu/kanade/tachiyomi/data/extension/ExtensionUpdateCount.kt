package eu.kanade.tachiyomi.data.extension

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.extension.ExtensionManager
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionInfo
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Keeps J2K's `ext_updates_count`, which the Browse tab shows. */
@Inject
class ExtensionUpdateCount(
    private val catalog: AppExtensionsCatalog,
    private val manager: ExtensionManager,
    private val reader: RepoReader,
    private val preferences: Preferences,
) {
    suspend fun keep() {
        val indexRead =
            combine(manager.available, reader.pluginIndex) { apks, plugins ->
                apks.isNotEmpty() || plugins.isNotEmpty()
            }

        keepExtensionUpdateCount(rows = catalog.extensions, indexRead = indexRead, preferences = preferences)
    }
}

// Before a repository was read nothing has an update, which must not clear the count the last read found.
internal suspend fun keepExtensionUpdateCount(
    rows: Flow<List<ExtensionInfo>>,
    indexRead: Flow<Boolean>,
    preferences: Preferences,
) {
    combine(rows, indexRead) { list, read ->
        if (read) list.count { row -> row.state == ExtensionState.HAS_UPDATE } else null
    }.collect { count ->
        if (count != null) preferences.extensionUpdatesCount().set(count)
    }
}
