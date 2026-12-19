package eu.kanade.tachiyomi.feature.extensions.state

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.preferences.Preferences

/** Builds the details ViewModel for the extension the route names. */
@Inject
class ExtensionDetailsViewModelFactory(
    private val details: ExtensionDetailsCatalog,
    private val catalog: ExtensionsCatalog,
    private val preferences: Preferences,
) {
    fun create(id: String): ExtensionDetailsViewModel =
        ExtensionDetailsViewModel(id = id, details = details, catalog = catalog, preferences = preferences)
}
