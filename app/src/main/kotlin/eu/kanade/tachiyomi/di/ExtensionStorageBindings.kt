package eu.kanade.tachiyomi.di

import android.app.Application
import android.content.Context
import androidx.preference.PreferenceManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.data.extension.PreferencesExtensionRepoStore
import eu.kanade.tachiyomi.data.extension.PreferencesExtensionUpdateSettings
import eu.kanade.tachiyomi.data.extension.PreferencesTrustedExtensionStore
import eu.kanade.tachiyomi.extension.AndroidExtensionPackages
import eu.kanade.tachiyomi.extension.ExtensionPackages
import eu.kanade.tachiyomi.extension.ExtensionRepoStore
import eu.kanade.tachiyomi.extension.ExtensionTrust
import eu.kanade.tachiyomi.extension.ExtensionUpdateSettings
import eu.kanade.tachiyomi.extension.PrivateExtensionStore
import eu.kanade.tachiyomi.extension.TrustedExtensionStore
import kotlinx.serialization.json.Json
import java.io.File

@BindingContainer
@ContributesTo(AppScope::class)
object ExtensionStorageBindings {
    private const val PRIVATE_EXTENSIONS_DIRECTORY = "extensions"

    @Provides
    @SingleIn(AppScope::class)
    fun provideExtensionRepoStore(
        application: Application,
        json: Json,
    ): PreferencesExtensionRepoStore =
        PreferencesExtensionRepoStore(
            preferences =
                application
                    .getSharedPreferences(PreferencesExtensionRepoStore.PREFERENCES_NAME, Context.MODE_PRIVATE),
            json = json,
        )

    @Provides
    fun bindExtensionRepoStore(store: PreferencesExtensionRepoStore): ExtensionRepoStore = store

    @Provides
    @SingleIn(AppScope::class)
    fun provideExtensionUpdateSettings(application: Application): PreferencesExtensionUpdateSettings =
        PreferencesExtensionUpdateSettings(PreferenceManager.getDefaultSharedPreferences(application))

    @Provides
    fun bindExtensionUpdateSettings(settings: PreferencesExtensionUpdateSettings): ExtensionUpdateSettings = settings

    @Provides
    @SingleIn(AppScope::class)
    fun provideTrustedExtensionStore(application: Application): TrustedExtensionStore =
        PreferencesTrustedExtensionStore(
            application.getSharedPreferences(PreferencesTrustedExtensionStore.PREFERENCES_NAME, Context.MODE_PRIVATE),
        )

    @Provides
    @SingleIn(AppScope::class)
    fun providePrivateExtensionStore(application: Application): PrivateExtensionStore =
        PrivateExtensionStore(File(application.filesDir, PRIVATE_EXTENSIONS_DIRECTORY))

    @Provides
    @SingleIn(AppScope::class)
    fun provideAndroidPackages(
        application: Application,
        privateStore: PrivateExtensionStore,
    ): AndroidExtensionPackages = AndroidExtensionPackages(application.packageManager, privateStore)

    @Provides
    fun bindExtensionPackages(packages: AndroidExtensionPackages): ExtensionPackages = packages

    @Provides
    @SingleIn(AppScope::class)
    fun provideExtensionTrust(store: TrustedExtensionStore): ExtensionTrust = ExtensionTrust(store)
}
