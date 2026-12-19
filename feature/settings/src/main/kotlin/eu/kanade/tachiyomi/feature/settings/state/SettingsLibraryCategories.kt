package eu.kanade.tachiyomi.feature.settings.state

/** The library categories of both kinds. The app answers it from its category repository. */
fun interface SettingsLibraryCategories {
    suspend fun load(): List<SettingsLibraryCategory>
}
