package eu.kanade.tachiyomi.extension.novel

import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.network.awaitSuccess
import eu.kanade.tachiyomi.novel.plugins.NovelBytecodeCache
import eu.kanade.tachiyomi.novel.plugins.NovelJsContext
import eu.kanade.tachiyomi.novel.plugins.NovelJsHost
import eu.kanade.tachiyomi.novel.plugins.NovelLogger
import eu.kanade.tachiyomi.novel.plugins.NovelNetworkPolicy
import eu.kanade.tachiyomi.novel.plugins.NovelPluginException
import eu.kanade.tachiyomi.novel.plugins.NovelPluginMeta
import eu.kanade.tachiyomi.novel.plugins.NovelPluginStorage
import eu.kanade.tachiyomi.novel.plugins.NovelReaderScript
import eu.kanade.tachiyomi.novel.plugins.NovelRuntimePool
import eu.kanade.tachiyomi.novel.plugins.NovelWebviewFetcher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

// Collaborators are injected for tests; install, uninstall and reload share one mutex; the pool owns contexts.

/**
 * Installs, removes and loads LNReader plugins and registers each installed plugin as a [NovelPluginSource] in
 * [SourceRegistry]. Plugin contexts are created lazily by one shared [NovelRuntimePool], so a plugin that is not
 * used costs no QuickJS memory.
 */
@Suppress("LongParameterList", "TooManyFunctions", "MissingUseCall")
class NovelPluginManager(
    private val store: NovelPluginStore,
    private val registry: SourceRegistry,
    private val client: () -> OkHttpClient,
    private val storage: NovelPluginStorage,
    private val bytecode: NovelBytecodeCache,
    private val webview: NovelWebviewFetcher,
    private val logger: NovelLogger,
    private val ioDispatcher: CoroutineDispatcher,
    defaultDispatcher: CoroutineDispatcher,
    private val networkPolicy: NovelNetworkPolicy = NovelNetworkPolicy.PublicOnly,
) {
    private val mutex = Mutex()
    private val backfilled: MutableSet<String> = ConcurrentHashMap.newKeySet()
    private val _installed = MutableStateFlow(emptyList<InstalledNovelPlugin>())
    val installed: StateFlow<List<InstalledNovelPlugin>> = _installed.asStateFlow()
    private val pool = NovelRuntimePool(dispatcher = defaultDispatcher) { pluginId -> createContext(pluginId) }
    private val scriptRunner = NovelReaderScript(bytecode)
    private val chapterScript =
        NovelChapterScript(
            script = { pluginId -> withContext(ioDispatcher) { store.readerScript(pluginId) } },
            transform = { html, script -> scriptRunner.transform(html = html, script = script) },
            logger = logger,
        )

    /** Reloads the store and replaces the registered sources of changed or removed plugins. */
    suspend fun reloadInstalled() {
        mutex.withLock {
            reloadLocked()
        }
    }

    /**
     * Fetches the reader script (customJS) of installed plugins that declare one but have none stored, such as plugins
     * installed before reader scripts were kept. At most [MAX_BACKFILL_PER_RUN] plugins are fetched per call. A plugin
     * is done once its script is saved or it has no usable script URL; a failed download is logged and tried again on
     * the next call. Returns how many scripts were saved.
     */
    suspend fun backfillReaderScripts(): Int {
        val pending =
            withContext(ioDispatcher) {
                _installed.value
                    .asSequence()
                    .filter { plugin -> plugin.id !in backfilled && !plugin.entry.customJS.isNullOrBlank() }
                    .filter { plugin -> !store.hasReaderScript(plugin.id) }
                    .take(MAX_BACKFILL_PER_RUN)
                    .toList()
            }

        var saved = 0

        for (plugin in pending) {
            val url = readerScriptUrl(plugin.entry)
            val script = url?.let { address -> fetchReaderScript(entry = plugin.entry, url = address) }

            if (script != null && saveBackfilledScript(plugin = plugin, script = script)) saved++

            // Without a usable URL there is nothing to fetch later; a failed download stays pending.
            if (url == null || script != null) backfilled += plugin.id
        }

        return saved
    }

    /** Fetches an LNReader repository index. A body above [MAX_INDEX_BYTES] or another format fails. */
    suspend fun fetchIndex(url: String): Result<List<NovelPluginEntry>> =
        downloadText(url = url, maxBytes = MAX_INDEX_BYTES, what = "Novel plugin index").mapCatching { text ->
            NovelPluginEntry.parseIndex(text, repoUrl = url)
                ?: throw NovelPluginException("$url is not an LNReader plugin index")
        }

    /** Downloads [entry] from its repository and installs it in place of an older version. */
    suspend fun install(entry: NovelPluginEntry): Result<InstalledNovelPlugin> {
        val code =
            downloadText(url = entry.url, maxBytes = MAX_PLUGIN_CODE_BYTES, what = "Plugin ${entry.id}")
                .getOrElse { error -> return Result.failure(error) }

        val icon = downloadIcon(entry)
        val script = downloadReaderScript(entry)

        return installPlugin(entry = entry, code = code, icon = icon, readerScript = script)
    }

    /** Validates [code], saves the plugin files and registers its source. */
    suspend fun install(
        entry: NovelPluginEntry,
        code: String,
    ): Result<InstalledNovelPlugin> = installPlugin(entry = entry, code = code, icon = null, readerScript = null)

    /** Removes the plugin, its storage, bytecode cache and source. Returns whether it was installed. */
    suspend fun uninstall(pluginId: String): Boolean =
        mutex.withLock {
            val isInstalled = _installed.value.any { plugin -> plugin.id == pluginId }

            pool.invalidate(pluginId)
            NovelJsHost.clearSessionStorage(pluginId)
            bytecode.remove(pluginId)

            try {
                withContext(ioDispatcher) {
                    store.remove(pluginId)
                    storage.clear(pluginId)
                }
            } finally {
                withContext(NonCancellable) { reloadLocked() }
            }

            isInstalled
        }

    /** Closes all plugin contexts; tests and app shutdown use it. */
    suspend fun close() {
        pool.closeAll()
    }

    fun installedPlugin(pluginId: String): InstalledNovelPlugin? =
        _installed.value.firstOrNull { plugin -> plugin.id == pluginId }

    fun pluginIdOfSource(sourceId: Long): String? =
        _installed.value.firstOrNull { plugin -> plugin.entry.sourceId == sourceId }?.id

    private suspend fun installPlugin(
        entry: NovelPluginEntry,
        code: String,
        icon: ByteArray?,
        readerScript: String?,
    ): Result<InstalledNovelPlugin> =
        try {
            require(entry.id.isNotBlank()) { "Plugin id must not be blank" }
            require(entry.id.length <= MAX_PLUGIN_ID_CHARS) { "Plugin id is too long" }
            require(code.isNotEmpty()) { "Plugin code must not be empty" }
            require(code.length <= MAX_PLUGIN_CODE_CHARS) { "Plugin code is too large" }

            mutex.withLock {
                val meta = loadMeta(entry = entry, code = code)

                pool.invalidate(entry.id)
                withContext(ioDispatcher) {
                    store.save(entry = entry, meta = meta, code = code, icon = icon, readerScript = readerScript)
                }

                reloadLocked()
                val plugin =
                    _installed.value.firstOrNull { installed -> installed.id == entry.id }
                        ?: error("Installed plugin ${entry.id} is missing from the store")

                Result.success(plugin)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: NovelPluginException) {
            Result.failure(e)
        } catch (e: IOException) {
            Result.failure(e)
        } catch (e: IllegalArgumentException) {
            Result.failure(e)
        } catch (e: IllegalStateException) {
            Result.failure(e)
        }

    private suspend fun reloadLocked() {
        val plugins = withContext(ioDispatcher) { store.list() }
        val previous = _installed.value.associateBy { plugin -> plugin.id }

        for ((id, old) in previous) {
            val current = plugins.firstOrNull { plugin -> plugin.id == id }

            if (current == old) continue

            pool.invalidate(id)
            registry.remove(ownerId(id))

            if (current == null) NovelJsHost.clearSessionStorage(id)
        }

        for (plugin in plugins) {
            if (previous[plugin.id] == plugin) continue

            val source =
                NovelPluginSource(
                    meta = plugin.meta,
                    lang = plugin.entry.language,
                    pool = pool,
                    chapterScript = chapterScript,
                )

            registry.replace(ownerId(plugin.id), listOf(source))
        }

        _installed.value = plugins
    }

    private suspend fun loadMeta(
        entry: NovelPluginEntry,
        code: String,
    ): NovelPluginMeta {
        val host = host(pluginId = entry.id, site = entry.site)

        return NovelJsContext
            .create(pluginId = entry.id, pluginCode = code, host = host, bytecode = bytecode)
            .use { context ->
                val meta = context.meta

                if (meta.id != entry.id) {
                    throw NovelPluginException("The plugin says it is ${meta.id}, the repository says ${entry.id}")
                }

                meta
            }
    }

    private suspend fun createContext(pluginId: String): NovelJsContext {
        val plugin =
            _installed.value.firstOrNull { installed -> installed.id == pluginId }
                ?: throw NovelPluginException("Novel plugin $pluginId is not installed")
        val code = withContext(ioDispatcher) { store.code(pluginId) }
        val site = plugin.meta.site.ifBlank { plugin.entry.site }

        return NovelJsContext.create(
            pluginId = pluginId,
            pluginCode = code,
            host = host(pluginId = pluginId, site = site),
            bytecode = bytecode,
        )
    }

    private fun host(
        pluginId: String,
        site: String,
    ): NovelJsHost =
        NovelJsHost(
            pluginId = pluginId,
            client = client(),
            storage = storage,
            webview = webview,
            networkPolicy = networkPolicy,
            logger = logger,
        ).apply {
            this.site = site
        }

    // The customJS is optional: a failed download installs the plugin without it.
    private suspend fun downloadReaderScript(entry: NovelPluginEntry): String? =
        readerScriptUrl(entry)?.let { url -> fetchReaderScript(entry = entry, url = url) }

    private fun readerScriptUrl(entry: NovelPluginEntry): HttpUrl? =
        entry.customJS
            ?.trim()
            ?.toHttpUrlOrNull()
            ?.takeIf { candidate -> networkPolicy.allows(candidate) }

    // Saved only while the same version is installed, so a script never lands on a plugin updated meanwhile.
    private suspend fun saveBackfilledScript(
        plugin: InstalledNovelPlugin,
        script: String,
    ): Boolean =
        mutex.withLock {
            val isSameVersion = _installed.value.firstOrNull { installed -> installed.id == plugin.id } == plugin

            try {
                isSameVersion && withContext(ioDispatcher) { store.saveReaderScript(id = plugin.id, script = script) }
            } catch (e: IOException) {
                logScriptSaveFailure(pluginId = plugin.id, error = e)
            } catch (e: IllegalArgumentException) {
                logScriptSaveFailure(pluginId = plugin.id, error = e)
            }
        }

    private fun logScriptSaveFailure(
        pluginId: String,
        error: Exception,
    ): Boolean {
        logger.log(
            pluginId = pluginId,
            level = "w",
            message = "Could not save the reader script: ${error.message ?: error::class.simpleName}",
        )

        return false
    }

    private suspend fun fetchReaderScript(
        entry: NovelPluginEntry,
        url: HttpUrl,
    ): String? {
        val script = downloadText(url = url.toString(), maxBytes = MAX_READER_SCRIPT_BYTES, what = "Reader script")
        val error = script.exceptionOrNull()

        if (error != null) {
            logger.log(
                pluginId = entry.id,
                level = "w",
                message = "Could not download the reader script: ${error.message ?: error::class.simpleName}",
            )
        }

        return script.getOrNull()
    }

    private suspend fun downloadIcon(entry: NovelPluginEntry): ByteArray? {
        val url =
            entry.iconUrl
                ?.trim()
                ?.toHttpUrlOrNull()
                ?.takeIf { candidate ->
                    candidate.username.isEmpty() &&
                        candidate.password.isEmpty() &&
                        networkPolicy.allows(candidate)
                }

        return url?.let { parsed -> fetchIcon(entry = entry, url = parsed) }
    }

    private suspend fun fetchIcon(
        entry: NovelPluginEntry,
        url: HttpUrl,
    ): ByteArray? =
        try {
            val response = iconClient().newCall(GET(url.toString())).awaitSuccess()

            withContext(ioDispatcher) {
                response.use { result ->
                    val body = result.body

                    if (body.contentLength() > MAX_ICON_BYTES) {
                        null
                    } else {
                        body.source().use { source ->
                            if (source.request(MAX_ICON_BYTES + 1)) null else source.readByteArray()
                        }
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            logIconFailure(entry = entry, error = e)
        } catch (e: IllegalStateException) {
            logIconFailure(entry = entry, error = e)
        }

    private fun iconClient(): OkHttpClient =
        client()
            .newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .build()

    private fun logIconFailure(
        entry: NovelPluginEntry,
        error: Exception,
    ): ByteArray? {
        logger.log(
            pluginId = entry.id,
            level = "w",
            message = "Could not download the plugin icon: ${error.message ?: error::class.simpleName}",
        )

        return null
    }

    private suspend fun downloadText(
        url: String,
        maxBytes: Long,
        what: String,
    ): Result<String> =
        try {
            val target = requireHttpUrl(url = url, what = what)
            val response = client().newCall(GET(target)).awaitSuccess()

            withContext(ioDispatcher) {
                Result.success(
                    response.use { result ->
                        result.body.source().use { source ->
                            if (source.request(maxBytes + 1)) {
                                throw NovelPluginException("$what from $url is larger than $maxBytes bytes")
                            }

                            source.readUtf8()
                        }
                    },
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: NovelPluginException) {
            Result.failure(e)
        } catch (e: IOException) {
            Result.failure(e)
        } catch (e: IllegalStateException) {
            Result.failure(e)
        } catch (e: IllegalArgumentException) {
            Result.failure(e)
        }

    private fun requireHttpUrl(
        url: String,
        what: String,
    ): String {
        val parsed = url.toHttpUrlOrNull() ?: throw NovelPluginException("$what URL is invalid: $url")

        require(parsed.username.isEmpty() && parsed.password.isEmpty()) { "$what URL must not contain credentials" }

        return parsed.toString()
    }

    private companion object {
        const val MAX_INDEX_BYTES = 8L shl 20
        const val MAX_PLUGIN_CODE_BYTES = 8L shl 20
        const val MAX_PLUGIN_CODE_CHARS = 4 shl 20
        const val MAX_PLUGIN_ID_CHARS = 256
        const val MAX_ICON_BYTES = 1L shl 20
        const val MAX_READER_SCRIPT_BYTES = 256L shl 10
        const val MAX_BACKFILL_PER_RUN = 32
        const val OWNER_PREFIX = "lnreader:"

        fun ownerId(pluginId: String): String = OWNER_PREFIX + pluginId
    }
}
