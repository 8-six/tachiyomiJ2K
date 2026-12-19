package eu.kanade.tachiyomi.di

import android.app.Application
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.extension.novel.NovelPluginSettings
import eu.kanade.tachiyomi.extension.settings.ExtensionSourceSettings
import eu.kanade.tachiyomi.novel.plugins.NovelPluginStorage

@BindingContainer
@ContributesTo(AppScope::class)
object SourceSettingsBindings {
    // One instance keeps each source's screen and listeners between visits to its settings.
    @Provides
    @SingleIn(AppScope::class)
    fun provideExtensionSourceSettings(application: Application): ExtensionSourceSettings =
        ExtensionSourceSettings(application)

    @Provides
    fun provideNovelPluginSettings(storage: NovelPluginStorage): NovelPluginSettings = NovelPluginSettings(storage)
}
