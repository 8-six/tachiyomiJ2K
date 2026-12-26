package eu.kanade.tachiyomi.data.extension

import android.app.Application
import android.util.Log
import androidx.work.WorkManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.AppInfo
import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.di.ApplicationScope
import eu.kanade.tachiyomi.extension.ExtensionManager
import eu.kanade.tachiyomi.extension.ExtensionUpdateSettings
import eu.kanade.tachiyomi.extension.PackageChangeReceiver
import eu.kanade.tachiyomi.extension.novel.NovelPluginManager
import eu.kanade.tachiyomi.extension.update.scheduleExtensionUpdateCheck
import eu.kanade.tachiyomi.network.JavaScriptEngine
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.source.model.SManga
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.protobuf.ProtoBuf
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.fullType

/**
 * Prepares what extensions need and loads the installed ones. Called once from [Application.onCreate].
 *
 * Extensions read their collaborators from Injekt in their constructors, so [provideToExtensions] runs before the first
 * load. One for the whole app: whoever awaits the first load must ask the instance that was started.
 */
@Inject
@SingleIn(AppScope::class)
@Suppress("LongParameterList") // Each parameter is a graph collaborator; a holder class would add nothing.
class ExtensionStartup(
    private val application: Application,
    private val networkHelper: NetworkHelper,
    private val json: Json,
    private val receiver: PackageChangeReceiver,
    private val manager: ExtensionManager,
    private val novelPlugins: NovelPluginManager,
    private val updateSettings: ExtensionUpdateSettings,
    private val preferences: Preferences,
    private val updateCount: ExtensionUpdateCount,
    @ApplicationScope private val scope: CoroutineScope,
) {
    private val firstLoad = CompletableDeferred<Unit>()

    /** Returns once the installed extensions and plugins have been loaded for the first time. */
    suspend fun awaitFirstLoad() {
        firstLoad.await()
    }

    fun start() {
        AppInfo.configure(
            versionCode = BuildConfig.VERSION_CODE,
            versionName = BuildConfig.VERSION_NAME,
            maxContentRating = {
                if (preferences.showNsfwSources().get()) SManga.ContentRating.Adults else SManga.ContentRating.Teen
            },
        )

        provideToExtensions(application = application, networkHelper = networkHelper, json = json)

        // Registered first, so a package that changes during the first load is read again afterwards.
        receiver.register(application)

        // Off the main thread, with the other schedules: building WorkManager is not needed for the first frame.
        scope.launch { scheduleExtensionUpdateCheck(WorkManager.getInstance(application), updateSettings) }

        scope.launch {
            reloadExtensions()
            reloadNovelPlugins()
            firstLoad.complete(Unit)
            backfillReaderScripts()
        }

        scope.launch { updateCount.keep() }
    }

    // Extension loading and package reads are third-party work: a failure must stay a log line, not crash the app.
    @Suppress("TooGenericExceptionCaught")
    private suspend fun reloadExtensions() {
        try {
            manager.reloadInstalled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Loading the installed extensions failed", e)
        }
    }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun reloadNovelPlugins() {
        try {
            novelPlugins.reloadInstalled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Loading the installed novel plugins failed", e)
        }
    }

    // Plugins installed before reader scripts were kept get theirs here; a failed download is retried next start.
    @Suppress("TooGenericExceptionCaught")
    private suspend fun backfillReaderScripts() {
        try {
            novelPlugins.backfillReaderScripts()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Fetching missing novel plugin reader scripts failed", e)
        }
    }

    private companion object {
        const val TAG = "ExtensionStartup"
    }
}

/** Everything of J2K's Injekt module that the extension libraries let an extension ask for. */
@OptIn(ExperimentalSerializationApi::class) // Only the instance is passed on.
internal fun provideToExtensions(
    application: Application,
    networkHelper: NetworkHelper,
    json: Json,
) {
    Injekt.addSingleton(fullType<Application>(), application)
    Injekt.addSingleton(fullType<NetworkHelper>(), networkHelper)
    Injekt.addSingleton(fullType<JavaScriptEngine>(), JavaScriptEngine(application))
    Injekt.addSingleton(fullType<Json>(), json)
    Injekt.addSingleton(fullType<ProtoBuf>(), ProtoBuf)
}
