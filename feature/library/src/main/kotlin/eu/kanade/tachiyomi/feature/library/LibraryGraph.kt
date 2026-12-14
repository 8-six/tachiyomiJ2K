package eu.kanade.tachiyomi.feature.library

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import eu.kanade.tachiyomi.feature.library.state.LibraryViewModel

/** Merged into the app graph; the navigation entry reads the ViewModel from it. */
@ContributesTo(AppScope::class)
interface LibraryGraph {
    val libraryViewModel: LibraryViewModel
}
