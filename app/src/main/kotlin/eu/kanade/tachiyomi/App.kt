package eu.kanade.tachiyomi

import android.app.Application
import androidx.work.Configuration
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import dev.zacsweers.metro.createGraphFactory
import eu.kanade.tachiyomi.core.ui.cover.CoverImageLoader
import eu.kanade.tachiyomi.di.AppGraph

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

        graph.extensionStartup.start()
        graph.downloadCoordinator.start()
        graph.libraryUpdateScheduler.startScheduling()
        graph.backupScheduler.startScheduling()
        graph.localNovelKindRepair.start()
    }

    // Covers the user set on a work live in the database, so Coil needs a fetcher for them.
    override fun newImageLoader(context: PlatformContext): ImageLoader =
        CoverImageLoader.create(context = context, customCovers = { key -> graph.libraryEditing.custom.cover(key) })
}
