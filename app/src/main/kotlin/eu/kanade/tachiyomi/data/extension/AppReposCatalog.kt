package eu.kanade.tachiyomi.data.extension

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.di.IoDispatcher
import eu.kanade.tachiyomi.extension.ExtensionRepoClient
import eu.kanade.tachiyomi.extension.novel.NovelPluginManager
import eu.kanade.tachiyomi.feature.extensions.state.RepoInfo
import eu.kanade.tachiyomi.feature.extensions.state.RepoKind
import eu.kanade.tachiyomi.feature.extensions.state.ReposCatalog
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

/**
 * Extension repositories in [PreferencesExtensionRepoStore] (`extension_repos`, with the disabled flag and the index
 * metadata) and LNReader plugin repositories in `novel_plugin_repos`. A URL is read before it is saved: an extension
 * index through the repository client, which follows a `repo.json` pointer, and a plugin index through the plugin
 * manager, whose parser rejects an index of another format.
 */
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class AppReposCatalog(
    private val store: PreferencesExtensionRepoStore,
    private val client: ExtensionRepoClient,
    private val plugins: NovelPluginManager,
    private val preferences: Preferences,
    private val checks: RepoChecks,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ReposCatalog {
    override val repos: Flow<List<RepoInfo>> =
        combine(
            store.changes(),
            preferences.novelPluginRepos().changes(),
            checks.checks,
        ) { _, novels, read ->
            RepoListMapper.repos(stored = store.repos(), metadata = store.metadata(), plugins = novels, checks = read)
        }.distinctUntilChanged()
            .flowOn(ioDispatcher)

    // The index is parsed where it is read, so neither read may run on the main thread.
    override suspend fun validate(
        kind: RepoKind,
        url: String,
    ): String =
        withContext(ioDispatcher) {
            when (kind) {
                RepoKind.EXTENSION -> {
                    client.validateRepo(url)
                }

                RepoKind.PLUGIN -> {
                    val entries = plugins.fetchIndex(url).getOrThrow()

                    checks.record(RepoListMapper.pluginChecks(mapOf(url to Result.success(entries))))
                    url
                }
            }
        }

    override suspend fun save(
        kind: RepoKind,
        url: String,
        replaced: String?,
    ) {
        withContext(ioDispatcher) {
            when (kind) {
                RepoKind.EXTENSION -> {
                    replaced?.let { old -> remove(kind, old) }
                    store.add(url)
                }

                RepoKind.PLUGIN -> {
                    val repos = preferences.novelPluginRepos()
                    val kept = if (replaced == null) repos.get() else repos.get() - replaced

                    replaced?.let(checks::forget)
                    repos.set(kept + url)
                }
            }
        }
    }

    override suspend fun remove(
        kind: RepoKind,
        url: String,
    ) {
        withContext(ioDispatcher) {
            when (kind) {
                RepoKind.EXTENSION -> store.remove(url)
                RepoKind.PLUGIN -> preferences.novelPluginRepos().let { repos -> repos.set(repos.get() - url) }
            }

            checks.forget(url)
        }
    }

    override suspend fun setEnabled(
        url: String,
        isEnabled: Boolean,
    ) {
        withContext(ioDispatcher) { store.setEnabled(url, isEnabled) }
    }
}
