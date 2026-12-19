package eu.kanade.tachiyomi.data.extension

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.di.ApplicationScope
import eu.kanade.tachiyomi.extension.ExtensionManager
import eu.kanade.tachiyomi.extension.ExtensionRepoStore
import eu.kanade.tachiyomi.extension.novel.NovelPluginEntry
import eu.kanade.tachiyomi.extension.novel.NovelPluginManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Reads the extension repositories and every plugin repository at once, keeps the plugins the plugin indexes list,
 * and records how each read went for the repositories screen.
 *
 * A read runs in the application scope: a change on the repositories screen reaches the extension list even when the
 * screen is closed before the read ends, as J2K's repository screen does when it is left.
 */
@Inject
@SingleIn(AppScope::class)
class RepoReader(
    private val manager: ExtensionManager,
    private val plugins: NovelPluginManager,
    private val preferences: Preferences,
    private val store: ExtensionRepoStore,
    private val checks: RepoChecks,
    @param:ApplicationScope private val scope: CoroutineScope,
) {
    private val _pluginIndex = MutableStateFlow(emptyList<NovelPluginEntry>())

    /** The plugins of the last read. */
    val pluginIndex: StateFlow<List<NovelPluginEntry>> = _pluginIndex.asStateFlow()

    /** Returns how many repositories could not be read. */
    suspend fun read(): Int = scope.async { readAll() }.await()

    private suspend fun readAll(): Int =
        coroutineScope {
            val apks = async { manager.refreshAvailable() }
            val urls = preferences.novelPluginRepos().get().toList()
            val novels = urls.map { url -> async { plugins.fetchIndex(url) } }.awaitAll()
            val failures = apks.await()

            _pluginIndex.value = novels.flatMap { result -> result.getOrDefault(emptyList()) }
            checks.record(
                RepoListMapper.extensionChecks(
                    enabled = store.enabledRepos(),
                    failed = failures.mapTo(mutableSetOf()) { failure -> failure.indexUrl },
                    available = manager.available.value,
                ) + RepoListMapper.pluginChecks(urls.zip(novels).toMap()),
            )

            failures.size + novels.count { result -> result.isFailure }
        }
}
