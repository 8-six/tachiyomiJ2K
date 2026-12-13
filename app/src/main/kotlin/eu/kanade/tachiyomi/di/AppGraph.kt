package eu.kanade.tachiyomi.di

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import eu.kanade.tachiyomi.ui.start.StartViewModel

@DependencyGraph(AppScope::class)
interface AppGraph {
    val startViewModel: StartViewModel
}
