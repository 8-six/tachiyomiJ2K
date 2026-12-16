package eu.kanade.tachiyomi

import android.app.Application
import androidx.work.Configuration
import dev.zacsweers.metro.createGraphFactory
import eu.kanade.tachiyomi.di.AppGraph

class App :
    Application(),
    Configuration.Provider {
    val graph: AppGraph by lazy { createGraphFactory<AppGraph.Factory>().create(this) }

    // The default initializer is removed in the manifest, so the workers can get their dependencies.
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(graph.appWorkerFactory).build()

    override fun onCreate() {
        super.onCreate()

        graph.extensionStartup.start()
        graph.downloadCoordinator.start()
    }
}
