package eu.kanade.tachiyomi.feature.settings.state

/** The app's catalogue sources, matching J2K's `SourceManager.getCatalogueSources()`. */
fun interface SettingsCatalogueSources {
    fun sources(): List<SettingsCatalogueSource>
}
