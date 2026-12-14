package eu.kanade.tachiyomi.novel.plugin

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import eu.kanade.tachiyomi.data.database.DatabaseHelper
import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import eu.kanade.tachiyomi.extension.ExtensionManager
import eu.kanade.tachiyomi.extension.model.Extension
import eu.kanade.tachiyomi.extension.model.NOVEL_PLUGIN_PREFIX
import eu.kanade.tachiyomi.extension.model.novelPluginId
import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.network.awaitSuccess
import eu.kanade.tachiyomi.novel.NovelSourceRegistry
import eu.kanade.tachiyomi.novel.runtime.DbNovelPluginStorage
import eu.kanade.tachiyomi.novel.runtime.NovelBytecodeCache
import eu.kanade.tachiyomi.novel.runtime.NovelJsContext
import eu.kanade.tachiyomi.novel.runtime.NovelJsHost
import eu.kanade.tachiyomi.novel.runtime.NovelLogger
import eu.kanade.tachiyomi.novel.runtime.NovelPluginException
import eu.kanade.tachiyomi.novel.runtime.NovelPluginStorage
import eu.kanade.tachiyomi.novel.runtime.NovelReaderScript
import eu.kanade.tachiyomi.novel.runtime.NovelRuntimePool
import eu.kanade.tachiyomi.novel.runtime.NovelWebviewFetcher
import eu.kanade.tachiyomi.novel.runtime.webOrigin
import eu.kanade.tachiyomi.util.system.withIOContext
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.CookieJar
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import timber.log.Timber
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.io.File

// 8SIX -->

/**
 * Installs, updates and removes LNReader plugins from the repositories the user added, and runs them as novel
 * sources ([NovelPluginSource]) on the plugin runtime.
 */
class NovelPluginManager(
    private val context: Context,
    private val preferences: PreferencesHelper = Injekt.get(),
    private val network: NetworkHelper = Injekt.get(),
    val storage: NovelPluginStorage = DbNovelPluginStorage(Injekt.get<DatabaseHelper>().openHelper),
) {
    private val store = NovelPluginStore(File(context.filesDir, "novel-plugins"))
    private val bytecode =
        NovelBytecodeCache(File(context.codeCacheDir, "novel")) {
            context.assets
                .open("novel/runtime.js")
                .bufferedReader()
                .use { it.readText() }
        }
    private val installMutex = Mutex()
    private val readerScript = NovelReaderScript(bytecode)
    private val assetClient by lazy {
        network.client
            .newBuilder()
            .cookieJar(CookieJar.NO_COOKIES)
            .followRedirects(false)
            .build()
    }

    /** Loads hidden-WebView pages for `fetchViaWebview`; tests run without one. */
    @Volatile
    var webviewFetcher: NovelWebviewFetcher = HiddenWebViewFetcher(context, network)

    private val logger = NovelLogger { id, level, message -> Timber.tag("NovelPlugin/$id").log(priorityOf(level), message) }

    val pool =
        NovelRuntimePool { id ->
            withIOContext {
                val start = System.nanoTime()
                NovelJsContext.create(id, store.code(id), host(id), bytecode).also {
                    // Plan §4: under 300 ms with cached bytecode, under 1 s without
                    Timber.tag("NovelPlugin/$id").i("Context ready in %d ms (%s)", (System.nanoTime() - start) / 1_000_000, it.timings)
                }
            }
        }

    private val installedState = MutableStateFlow(store.list())
    val installedFlow: StateFlow<List<InstalledNovelPlugin>> = installedState.asStateFlow()

    private val availableState = MutableStateFlow(emptyList<NovelPluginEntry>())
    val availableFlow: StateFlow<List<NovelPluginEntry>> = availableState.asStateFlow()

    private val sources = mutableMapOf<String, NovelPluginSource>()

    init {
        updateRegistry()
        // With plugins installed, a plugin will likely run soon: pay quickjs-kt's one-time start in the background now
        if (installedState.value.isNotEmpty()) NovelJsContext.warmUpTypeConversion()
    }

    fun host(id: String) =
        NovelJsHost(id, network.client, storage, { url, site, options -> webviewFetcher.fetch(url, site, options) }, logger).apply {
            installedPlugin(id)?.let { site = it.meta.site.ifBlank { it.entry.site } }
        }

    /** The sources of the installed plugins. A source keeps its instance while its plugin version stays the same. */
    @Synchronized
    fun sources(plugins: List<InstalledNovelPlugin> = installedState.value): List<NovelPluginSource> {
        val ids = plugins.map { it.id }.toSet()
        sources.keys.retainAll(ids)
        return plugins.map { plugin ->
            sources[plugin.id]?.takeIf { it.plugin.copy(update = null) == plugin.copy(update = null) }
                ?: NovelPluginSource.create(plugin, pool, storage, readerScript::transform).also { sources[plugin.id] = it }
        }
    }

    /** Fetches every repository's index. A repository that fails is skipped. */
    suspend fun findAvailable() {
        // Disabled repositories stay listed but are not fetched, as for extension stores
        val repos = preferences.novelPluginRepos().get() - preferences.disabledExtensionRepos().get()
        val entries =
            coroutineScope {
                repos
                    .map { repo ->
                        async { runCatching { fetchIndex(repo) }.onFailure { Timber.w(it, "Novel repo $repo") }.getOrDefault(emptyList()) }
                    }.awaitAll()
            }.flatten()
        // The same plugin in several repositories: offer its newest version
        val newest =
            entries.groupBy { it.id }.map { (_, versions) ->
                versions.maxWith { a, b -> NovelPluginEntry.compareVersions(a.version, b.version) }
            }
        availableState.value = newest.sortedBy { it.name.lowercase() }
        refreshUpdates()
    }

    /** Fetches [url] and returns its plugins, or throws when it is not an LNReader plugin index. */
    suspend fun fetchIndex(url: String): List<NovelPluginEntry> =
        withIOContext {
            val text =
                network.client
                    .newCall(GET(url))
                    .awaitSuccess()
                    .use { it.body.string() }
            NovelPluginEntry.parseIndex(text, url) ?: throw IllegalArgumentException("$url is not an LNReader plugin index")
        }

    /** Downloads [entry], checks that it loads, and installs it in place of any older version. */
    suspend fun install(entry: NovelPluginEntry): InstalledNovelPlugin =
        installMutex.withLock {
            withIOContext {
                val code =
                    network.client
                        .newCall(GET(entry.url))
                        .awaitSuccess()
                        .use { it.body.string() }
                val meta =
                    NovelJsContext.create(entry.id, code, host(entry.id).apply { site = entry.site }, bytecode).use { context ->
                        context.meta.also {
                            if (it.id !=
                                entry.id
                            ) {
                                throw NovelPluginException("The plugin says it is ${it.id}, the repository says ${entry.id}")
                            }
                        }
                    }
                val icon =
                    entry.iconUrl?.takeIf(String::isNotBlank)?.let { url ->
                        runCatching {
                            network.client
                                .newCall(GET(url))
                                .awaitSuccess()
                                .use { it.body.bytes() }
                        }.getOrNull()
                    }
                val assets = NovelPluginAssets(fetchReaderAsset(entry, entry.customCSS), fetchReaderAsset(entry, entry.customJS))
                pool.invalidate(entry.id)
                store.save(entry, meta, code, assets)
                icon?.let { store.iconFile(entry.id).writeBytes(it) }
                reloadInstalled()
                installedState.value.first { it.id == entry.id }
            }
        }

    private suspend fun fetchReaderAsset(
        entry: NovelPluginEntry,
        path: String?,
    ): String? {
        if (path.isNullOrBlank()) return null
        val code = entry.url.toHttpUrl()
        val url = requireNotNull(code.resolve(path))
        require(url.isHttps && url.host == code.host && url.port == code.port && url.username.isEmpty() && url.password.isEmpty()) {
            "Plugin reader assets must use HTTPS on the plugin download origin"
        }
        return assetClient.newCall(GET(url.toString())).awaitSuccess().use { response ->
            val source = response.body.source()
            require(!source.request(262_145L)) { "Plugin reader asset exceeds 256 KiB" }
            source.readUtf8()
        }
    }

    suspend fun uninstall(id: String) {
        installMutex.withLock {
            pool.invalidate(id)
            NovelJsHost.clearSessionStorage(id)
            store.remove(id)
            bytecode.remove(id)
            reloadInstalled()
        }
    }

    internal suspend fun saveWebSession(
        pluginId: String,
        origin: String,
        local: String?,
        session: String?,
    ) {
        installMutex.withLock {
            val plugin = installedPlugin(pluginId) ?: return
            if (!plugin.meta.webStorageUtilized ||
                plugin.meta.site
                    .ifBlank { plugin.entry.site }
                    .toHttpUrlOrNull()
                    ?.webOrigin() != origin
            ) {
                return
            }
            withIOContext {
                local?.let { storage.set(pluginId, NovelPluginStorage.webStorageKey("local", origin), it, 0) }
                session?.let { NovelJsHost.saveSessionStorage(pluginId, origin, it) }
            }
        }
    }

    fun installedPlugin(id: String) = installedState.value.firstOrNull { it.id == id }

    fun pluginIdOfSource(sourceId: Long): String? = installedState.value.firstOrNull { it.entry.sourceId == sourceId }?.id

    private val icons = mutableMapOf<String, Pair<String, Drawable?>>()

    /** The plugin's icon, saved at install time. */
    @Synchronized
    fun icon(id: String): Drawable? {
        val version = installedPlugin(id)?.entry?.version ?: return null
        icons[id]?.takeIf { it.first == version }?.let { return it.second }
        val drawable =
            store.iconFile(id).takeIf(File::isFile)?.let { file ->
                BitmapFactory.decodeFile(file.path)?.let { BitmapDrawable(context.resources, it) }
            }
        icons[id] = version to drawable
        return drawable
    }

    /** Installed plugins shaped as extensions, for the extension list and its details screen. */
    fun installedAsExtensions(): List<Extension.Installed> {
        val sources = sources().associateBy { it.pluginId }
        return installedState.value.map { plugin ->
            Extension.Installed(
                name = plugin.entry.name,
                pkgName = NOVEL_PLUGIN_PREFIX + plugin.id,
                versionName = plugin.entry.version,
                versionCode = 0,
                libVersion = 0.0,
                lang = plugin.entry.language,
                isNsfw = false,
                pkgFactory = null,
                sources = listOfNotNull(sources[plugin.id]),
                icon = icon(plugin.id),
                hasUpdate = plugin.hasUpdate,
                isShared = false,
                repoUrl = plugin.entry.repoUrl.ifEmpty { null },
            )
        }
    }

    /** Plugins in the repositories that are not installed, shaped as extensions. */
    fun availableAsExtensions(includeInstalled: Boolean = false): List<Extension.Available> {
        val installed = installedState.value.map { it.id }.toSet()
        return availableState.value.filter { includeInstalled || it.id !in installed }.map { entry ->
            Extension.Available(
                name = entry.name,
                pkgName = NOVEL_PLUGIN_PREFIX + entry.id,
                versionName = entry.version,
                versionCode = 0,
                libVersion = 0.0,
                lang = entry.language,
                isNsfw = false,
                apkName = "",
                iconUrl = entry.iconUrl.orEmpty(),
                sources = listOf(Extension.AvailableSource(entry.name, entry.sourceId, entry.language, entry.site)),
                repoUrl = entry.repoUrl,
            )
        }
    }

    /** Installs the newest version of [id] found in the repositories. */
    suspend fun update(id: String): InstalledNovelPlugin? = availableState.value.firstOrNull { it.id == id }?.let { install(it) }

    fun availableEntry(id: String) = availableState.value.firstOrNull { it.id == id }

    val updateCount: Int get() = installedState.value.count { it.hasUpdate }

    /** Pending plugin updates shaped as extensions, for the update notification. */
    fun updatesAsExtensions(): List<Extension.Available> {
        val updates =
            installedState.value
                .mapNotNull { it.update }
                .map { it.id }
                .toSet()
        return availableAsExtensions(includeInstalled = true).filter { it.novelPluginId in updates }
    }

    private fun reloadInstalled() {
        installedState.value = store.list()
        refreshUpdates()
        updateRegistry()
    }

    private fun refreshUpdates() {
        val available = availableState.value.associateBy { it.id }
        installedState.value =
            installedState.value.map { plugin ->
                val newer =
                    available[plugin.id]?.takeIf {
                        val version = NovelPluginEntry.compareVersions(it.version, plugin.entry.version)
                        version > 0 ||
                            version == 0 &&
                            (
                                !it.customCSS.isNullOrBlank() &&
                                    plugin.assets.css == null ||
                                    !it.customJS.isNullOrBlank() &&
                                    plugin.assets.js == null
                            )
                    }
                plugin.copy(update = newer)
            }
        // The badge on Browse counts extension and plugin updates together
        val extensionUpdates =
            Injekt
                .get<ExtensionManager>()
                .installedExtensionsFlow.value
                .count { it.hasUpdate }
        preferences.extensionUpdatesCount().set(extensionUpdates + updateCount)
    }

    private fun updateRegistry() {
        NovelSourceRegistry.sourceIds = installedState.value.map { it.entry.sourceId }.toSet()
    }

    private fun priorityOf(level: String) =
        when (level) {
            "e" -> android.util.Log.ERROR
            "w" -> android.util.Log.WARN
            "i" -> android.util.Log.INFO
            else -> android.util.Log.DEBUG
        }
}
// 8SIX <--
