package eu.kanade.tachiyomi.feature.library

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import eu.kanade.tachiyomi.feature.library.categories.CategoriesViewModel
import eu.kanade.tachiyomi.feature.library.duplicates.DuplicatesViewModel
import eu.kanade.tachiyomi.feature.library.state.LibraryViewModel

/** Merged into the app graph; the navigation entries read the ViewModels from it. */
@ContributesTo(AppScope::class)
interface LibraryGraph {
    val libraryViewModel: LibraryViewModel
    val categoriesViewModel: CategoriesViewModel
    val duplicatesViewModel: DuplicatesViewModel
}
