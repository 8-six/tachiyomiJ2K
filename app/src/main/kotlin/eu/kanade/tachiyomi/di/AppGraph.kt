package eu.kanade.tachiyomi.di

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import eu.kanade.tachiyomi.ui.start.StartViewModel

/**
 * The application graph. Feature modules contribute bindings to [AppScope] as they arrive.
 * Add a `@DependencyGraph.Factory` that takes the `Application` when the first binding needs it.
 */
@DependencyGraph(AppScope::class)
interface AppGraph {
    val startViewModel: StartViewModel
}
