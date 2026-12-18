package eu.kanade.tachiyomi.di

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import eu.kanade.tachiyomi.core.data.CategoryRepository
import eu.kanade.tachiyomi.data.settings.RepositorySettingsCategories
import eu.kanade.tachiyomi.extension.TrustedExtensionStore
import eu.kanade.tachiyomi.feature.extensions.state.ReposCatalog
import eu.kanade.tachiyomi.feature.settings.state.ExtensionTrustRevoker
import eu.kanade.tachiyomi.feature.settings.state.SettingsExtensionStores
import eu.kanade.tachiyomi.feature.settings.state.SettingsLibraryCategories
import kotlinx.coroutines.flow.map

/** What the settings pages read from the library and the extension stores, and the trust store Browse clears. */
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
}
