package eu.kanade.tachiyomi.data.extension

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.extension.ExtensionManager
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionInfo
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionState
import kotlinx.coroutines.flow.combine

/** Keeps J2K's `ext_updates_count`, which the Browse navigation item shows, in step with the extension list. */
@Inject
class ExtensionUpdateCount(
    private val catalog: AppExtensionsCatalog,
    private val manager: ExtensionManager,
    private val reader: RepoReader,
    private val preferences: Preferences,
) {
    suspend fun keep() {
        combine(
            flow = catalog.extensions,
            flow2 = manager.available,
            flow3 = reader.pluginIndex,
        ) { extensions, available, plugins ->
            updateCountOf(extensions = extensions, isRepositoryRead = available.isNotEmpty() || plugins.isNotEmpty())
        }.collect { count ->
            if (count != null) preferences.extensionUpdatesCount().set(count)
        }
    }
}

// Before a repository is read nothing is known to be newer, so the stored count stands.
internal fun updateCountOf(
    extensions: List<ExtensionInfo>,
    isRepositoryRead: Boolean,
): Int? = if (isRepositoryRead) extensions.count { extension -> extension.state == ExtensionState.HAS_UPDATE } else null
