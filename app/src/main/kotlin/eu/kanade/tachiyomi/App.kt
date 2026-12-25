package eu.kanade.tachiyomi

import android.app.Application
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.work.Configuration
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import dev.zacsweers.metro.createGraphFactory
import eu.kanade.tachiyomi.core.ui.cover.CoverImageLoader
import eu.kanade.tachiyomi.crash.GlobalExceptionHandler
import eu.kanade.tachiyomi.data.browse.ExtensionIconFetcher
import eu.kanade.tachiyomi.data.network.AppSourceCoverRequests
import eu.kanade.tachiyomi.di.AppGraph
import kotlinx.coroutines.launch

private const val CRASH_PROCESS_SUFFIX = ":error_handler"

class App :
    Application(),
    Configuration.Provider,
    SingletonImageLoader.Factory {
    val graph: AppGraph by lazy { createGraphFactory<AppGraph.Factory>().create(this) }

    // The default initializer is removed in the manifest, so the workers can get their dependencies.
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(graph.appWorkerFactory).build()

    override fun onCreate() {
        super.onCreate()

        // The crash screen runs in its own process, which starts none of the app's jobs and hands its own crash to
        // the system, so it cannot relaunch itself in a loop.
        if (getProcessName().endsWith(CRASH_PROCESS_SUFFIX)) return

        GlobalExceptionHandler.install(this)

        graph.extensionStartup.start()
        graph.downloadCoordinator.start()
        // Scheduling builds WorkManager, its database and every worker's dependencies: none of it is needed for the
        // first frame.
        graph.applicationScope.launch {
            graph.libraryUpdateScheduler.startScheduling()
            graph.backupScheduler.startScheduling()
            graph.appUpdateScheduler.startScheduling()
        }

        graph.applicationScope.launch { graph.downloadFolderFollower.follow() }

        graph.localNovelKindRepair.start()
        graph.updatesWidgetLockSync.start()
        graph.incognitoNotification.start()
        graph.enhancedAutoTracker.start()

        // J2K arms the lock when the whole app leaves the screen, not when one activity stops.
        ProcessLifecycleOwner.get().lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onStop(owner: LifecycleOwner) {
                    graph.appLock.onBackground()
                }
            },
        )
    }

    // Covers the user set on a work live in the database, so Coil needs a fetcher for them; a source's covers are asked
    // for as the source asks for its own pages.
    override fun newImageLoader(context: PlatformContext): ImageLoader =
        CoverImageLoader.create(
            context = context,
            customCovers = { key -> graph.libraryEditing.custom.cover(key) },
            callFactory = { graph.networkHelper.client },
            sourceCovers =
                AppSourceCoverRequests(
                    registry = graph.sourceRegistry,
                    memberSourceOf = { url -> graph.mergedCovers.sourceOf(url) },
                    awaitSources = { graph.extensionStartup.awaitFirstLoad() },
                ),
            components = { add(ExtensionIconFetcher.Factory(graph.extensionPackages::icon)) },
        )
}
