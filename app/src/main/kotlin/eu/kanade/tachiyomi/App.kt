package eu.kanade.tachiyomi

import android.app.Application
import dev.zacsweers.metro.createGraph
import eu.kanade.tachiyomi.di.AppGraph

class App : Application() {
    val graph: AppGraph by lazy { createGraph<AppGraph>() }
}
