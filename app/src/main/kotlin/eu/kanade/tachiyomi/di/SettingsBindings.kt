package eu.kanade.tachiyomi.di

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import eu.kanade.tachiyomi.core.data.CategoryRepository
import eu.kanade.tachiyomi.core.data.HistoryRepository
import eu.kanade.tachiyomi.core.download.DownloadLayout
import eu.kanade.tachiyomi.core.download.DownloadStorage
import eu.kanade.tachiyomi.core.download.DownloadUsageScanner
import eu.kanade.tachiyomi.data.settings.AppSettingsNovelFonts
import eu.kanade.tachiyomi.data.settings.RepositorySettingsCategories
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.extension.TrustedExtensionStore
import eu.kanade.tachiyomi.feature.extensions.state.ReposCatalog
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelFontFiles
import eu.kanade.tachiyomi.feature.reader.shared.lut.ReaderLutFiles
import eu.kanade.tachiyomi.feature.reader.shared.lut.ReaderLutImport
import eu.kanade.tachiyomi.feature.settings.state.ExtensionTrustRevoker
import eu.kanade.tachiyomi.feature.settings.state.SettingsCatalogueSource
import eu.kanade.tachiyomi.feature.settings.state.SettingsCatalogueSources
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadUsage
import eu.kanade.tachiyomi.feature.settings.state.SettingsExtensionStores
import eu.kanade.tachiyomi.feature.settings.state.SettingsHistoryCleaner
import eu.kanade.tachiyomi.feature.settings.state.SettingsLibraryCategories
import eu.kanade.tachiyomi.feature.settings.state.SettingsLutImporter
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelFonts
import eu.kanade.tachiyomi.source.CatalogueSource
import eu.kanade.tachiyomi.source.local.LocalSource
import eu.kanade.tachiyomi.source.local.LocalSourceStrings
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * What the settings pages read from the library, the download folder and the extension stores, the trust store
 * Browse clears and the reader LUT the Reader page imports.
 */
@BindingContainer
@ContributesTo(AppScope::class)
object SettingsBindings {
    @Provides
    fun provideLibraryCategories(repository: CategoryRepository): SettingsLibraryCategories =
        RepositorySettingsCategories(repository)

    @Provides
    fun provideExtensionStores(catalog: ReposCatalog): SettingsExtensionStores =
        SettingsExtensionStores { catalog.repos.map { stores -> stores.size } }

    @Provides
    fun provideExtensionTrustRevoker(store: TrustedExtensionStore): ExtensionTrustRevoker =
        ExtensionTrustRevoker(store::revokeAll)

    // J2K's SourceManager.getCatalogueSources(): the installed extension catalogue sources, then Local.
    @Suppress("DEPRECATION") // J2K matches the raw `lang` codes that enabledLanguages stores.
    @Provides
    fun provideCatalogueSources(
        registry: SourceRegistry,
        localStrings: LocalSourceStrings,
    ): SettingsCatalogueSources =
        SettingsCatalogueSources {
            registry.sources
                .filterIsInstance<CatalogueSource>()
                .map { source ->
                    SettingsCatalogueSource(id = source.id, name = source.name, language = source.lang)
                } +
                SettingsCatalogueSource(id = LocalSource.ID, name = localStrings.sourceName, language = "other")
        }

    @Provides
    fun provideHistoryCleaner(repository: HistoryRepository): SettingsHistoryCleaner =
        SettingsHistoryCleaner(repository::clearHistory)

    // Sized off the main thread, as the downloads storage page sizes its list.
    @Provides
    fun provideDownloadUsage(
        storage: DownloadStorage,
        layout: DownloadLayout,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): SettingsDownloadUsage =
        SettingsDownloadUsage {
            withContext(ioDispatcher) { DownloadUsageScanner(storage = storage, layout = layout).totalBytes() }
        }

    // The same store as the reader sheet's, so a LUT picked on either is the one the reader loads.
    @Provides
    fun provideLutImporter(
        files: ReaderLutFiles,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): SettingsLutImporter =
        SettingsLutImporter { uri ->
            withContext(ioDispatcher) { (files.import(uri) as? ReaderLutImport.Imported)?.name }
        }

    // The same folder as the reader sheet's, so a font imported on either shows in both.
    @Provides
    fun provideNovelFonts(
        files: NovelFontFiles,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): SettingsNovelFonts = AppSettingsNovelFonts(files = files, ioDispatcher = ioDispatcher)
}
