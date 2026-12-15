package eu.kanade.tachiyomi.di

import android.app.Application
import android.util.Log
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.extension.novel.FileNovelPluginStorage
import eu.kanade.tachiyomi.extension.novel.NovelPluginManager
import eu.kanade.tachiyomi.extension.novel.NovelPluginStore
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.novel.plugins.AndroidNovelWebviewFetcher
import eu.kanade.tachiyomi.novel.plugins.NovelBytecodeCache
import eu.kanade.tachiyomi.novel.plugins.NovelLogger
import eu.kanade.tachiyomi.novel.plugins.NovelPluginStorage
import eu.kanade.tachiyomi.novel.plugins.NovelWebviewFetcher
import kotlinx.coroutines.CoroutineDispatcher
import java.io.File

@BindingContainer
@ContributesTo(AppScope::class)
object NovelPluginBindings {
    private const val PLUGIN_DIRECTORY = "novel-plugins"
    private const val PLUGIN_STORAGE_DIRECTORY = "novel-plugin-storage"
    private const val BYTECODE_DIRECTORY = "novel"
    private const val TAG = "NovelPlugin"

    @Provides
    @SingleIn(AppScope::class)
    fun provideNovelPluginStore(application: Application): NovelPluginStore =
        NovelPluginStore(File(application.filesDir, PLUGIN_DIRECTORY))

    @Provides
    @SingleIn(AppScope::class)
    fun provideNovelPluginStorage(application: Application): NovelPluginStorage =
        FileNovelPluginStorage(File(application.filesDir, PLUGIN_STORAGE_DIRECTORY))

    @Provides
    @SingleIn(AppScope::class)
    fun provideNovelBytecodeCache(application: Application): NovelBytecodeCache =
        NovelBytecodeCache(File(application.codeCacheDir, BYTECODE_DIRECTORY)) {
            application.assets
                .open("novel/runtime.js")
                .bufferedReader()
                .use { it.readText() }
        }

    @Provides
    @SingleIn(AppScope::class)
    fun provideNovelWebviewFetcher(application: Application): NovelWebviewFetcher =
        AndroidNovelWebviewFetcher(application)

    @Provides
    @SingleIn(AppScope::class)
    fun provideNovelLogger(): NovelLogger =
        NovelLogger { pluginId, level, message ->
            val priority =
                when (level) {
                    "e" -> Log.ERROR
                    "w" -> Log.WARN
                    "i" -> Log.INFO
                    else -> Log.DEBUG
                }

            Log.println(priority, "$TAG/$pluginId", message)
        }

    @Suppress("LongParameterList") // A provider takes each collaborator of the constructor it calls.
    @Provides
    @SingleIn(AppScope::class)
    fun provideNovelPluginManager(
        store: NovelPluginStore,
        registry: SourceRegistry,
        networkHelper: NetworkHelper,
        storage: NovelPluginStorage,
        bytecode: NovelBytecodeCache,
        webview: NovelWebviewFetcher,
        logger: NovelLogger,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
        @DefaultDispatcher defaultDispatcher: CoroutineDispatcher,
    ): NovelPluginManager =
        NovelPluginManager(
            store = store,
            registry = registry,
            client = { networkHelper.client },
            storage = storage,
            bytecode = bytecode,
            webview = webview,
            logger = logger,
            ioDispatcher = ioDispatcher,
            defaultDispatcher = defaultDispatcher,
        )
}
