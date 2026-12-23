package eu.kanade.tachiyomi.feature.extensions.state

import kotlinx.coroutines.flow.Flow

/** Extensions and LNReader plugins as the list shows them; the app backs it with its extension and plugin managers. */
interface ExtensionsCatalog {
    /** Installed, untrusted and available extensions and plugins, again on every change. */
    val extensions: Flow<List<ExtensionInfo>>

    /**
     * Installs or updates [id] and reports each step; the flow ends after [InstallStep.INSTALLED] or an error. As
     * J2K's installer job, the install goes on when the collector leaves, and a second call follows the same one.
     */
    fun install(id: String): Flow<InstallStep>

    /** The ids still installing, which a screen opened again follows. */
    fun runningInstalls(): Set<String> = emptySet()

    /** Stops the install of [id]. */
    fun cancelInstall(id: String) {
        // A catalog whose installs end with their collector has nothing else to stop.
    }

    /** Trusts the signature of an untrusted extension and loads it. */
    suspend fun trust(id: String)

    /** Reads the repositories again and returns how many could not be read. */
    suspend fun refresh(): Int

    /** Removes an installed extension or plugin; a shared package goes through Android's uninstall dialog. */
    suspend fun uninstall(id: String)
}
