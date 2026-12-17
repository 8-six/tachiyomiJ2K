package eu.kanade.tachiyomi.feature.extensions

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionDetailsViewModelFactory
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsViewModel
import eu.kanade.tachiyomi.feature.extensions.state.ReposViewModel

/** Merged into the app graph; the navigation entry reads the ViewModel from it. */
@ContributesTo(AppScope::class)
interface ExtensionsGraph {
    val extensionsViewModel: ExtensionsViewModel

    val extensionDetailsViewModelFactory: ExtensionDetailsViewModelFactory

    val reposViewModel: ReposViewModel
}
