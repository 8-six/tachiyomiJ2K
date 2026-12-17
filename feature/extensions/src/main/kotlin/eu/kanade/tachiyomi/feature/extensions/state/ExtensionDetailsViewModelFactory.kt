package eu.kanade.tachiyomi.feature.extensions.state

import dev.zacsweers.metro.Inject

/** Builds the details ViewModel for the extension the route names. */
@Inject
class ExtensionDetailsViewModelFactory(
    private val details: ExtensionDetailsCatalog,
    private val catalog: ExtensionsCatalog,
) {
    fun create(id: String): ExtensionDetailsViewModel =
        ExtensionDetailsViewModel(id = id, details = details, catalog = catalog)
}
