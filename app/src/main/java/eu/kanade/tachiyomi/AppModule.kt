package eu.kanade.tachiyomi

import android.app.Application
import androidx.core.content.ContextCompat
import eu.kanade.tachiyomi.data.cache.ChapterCache
import eu.kanade.tachiyomi.data.cache.CoverCache
import eu.kanade.tachiyomi.data.database.DatabaseHelper
import eu.kanade.tachiyomi.data.download.DownloadManager
import eu.kanade.tachiyomi.data.library.CustomMangaManager
import eu.kanade.tachiyomi.data.library.WebhookNotifier
import eu.kanade.tachiyomi.data.preference.AndroidPreferenceStore
import eu.kanade.tachiyomi.data.preference.PreferenceStore
import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import eu.kanade.tachiyomi.data.track.TrackManager
import eu.kanade.tachiyomi.data.track.TrackPreferences
import eu.kanade.tachiyomi.extension.ExtensionManager
import eu.kanade.tachiyomi.extension.util.TrustExtension
import eu.kanade.tachiyomi.network.JavaScriptEngine
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.novel.plugin.NovelPluginManager
import eu.kanade.tachiyomi.source.SourceManager
import eu.kanade.tachiyomi.util.chapter.ChapterFilter
import eu.kanade.tachiyomi.util.manga.MangaShortcutManager
import kotlinx.serialization.json.Json
import kotlinx.serialization.protobuf.ProtoBuf
import uy.kohesive.injekt.api.InjektModule
import uy.kohesive.injekt.api.InjektRegistrar
import uy.kohesive.injekt.api.addSingleton
import uy.kohesive.injekt.api.addSingletonFactory
import uy.kohesive.injekt.api.get
import kotlin.concurrent.thread

class AppModule(
    val app: Application,
) : InjektModule {
    /**
     * Injekt builds a singleton with putIfAbsent, so two threads asking for the same type at the
     * same time would both run the factory. The worker thread below makes that possible, so each
     * factory goes through a synchronized lazy first.
     */
    private inline fun <reified T : Any> InjektRegistrar.addLazySingleton(crossinline factory: () -> T) {
        val instance = lazy { factory() }
        addSingletonFactory<T> { instance.value }
    }

    override fun InjektRegistrar.registerInjectables() {
        addSingleton(app)

        addLazySingleton<PreferenceStore> {
            AndroidPreferenceStore(app)
        }

        addLazySingleton { PreferencesHelper(app) }

        addLazySingleton { TrackPreferences(get()) }

        addLazySingleton { DatabaseHelper(app) }

        addLazySingleton { ChapterCache(app) }

        addLazySingleton { CoverCache(app) }

        addLazySingleton { NetworkHelper(app) }

        addLazySingleton { JavaScriptEngine(app) }

        addLazySingleton { SourceManager(app, get()) }
        addLazySingleton { ExtensionManager(app) }
        // 8SIX
        addLazySingleton { NovelPluginManager(app) }

        addLazySingleton { DownloadManager(app) }

        addLazySingleton { CustomMangaManager(app) }

        // KMK -->
        addLazySingleton { WebhookNotifier(get(), get()) }
        // KMK <--

        addLazySingleton { TrackManager(app) }

        addLazySingleton {
            Json {
                ignoreUnknownKeys = true
                explicitNulls = false
            }
        }

        addLazySingleton<ProtoBuf> {
            ProtoBuf
        }

        addLazySingleton { ChapterFilter() }

        addLazySingleton { MangaShortcutManager() }

        addLazySingleton { TrustExtension(get()) }

        // Preferences are needed by the first screen, so they stay on the main thread
        ContextCompat.getMainExecutor(app).execute {
            get<PreferencesHelper>()
        }

        // The rest is built on a worker thread so cold start doesn't wait for the database,
        // the extension list and the download cache. Singletons are lazy and synchronized, so a
        // screen that needs one earlier just waits for the same instance.
        thread(name = "app-init", priority = Thread.NORM_PRIORITY) {
            get<DatabaseHelper>()

            get<NetworkHelper>()

            get<SourceManager>()

            get<DownloadManager>()

            get<CustomMangaManager>()
        }
    }
}
