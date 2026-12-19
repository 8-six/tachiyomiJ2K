package eu.kanade.tachiyomi.di

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.feature.settings.state.SettingsAuthenticator
import eu.kanade.tachiyomi.ui.security.AppLock
import eu.kanade.tachiyomi.ui.security.SettingsUnlockPrompt

/** One app lock per process: J2K's lock state lives as long as the process, not an activity. */
@BindingContainer
@ContributesTo(AppScope::class)
object SecurityBindings {
    @Provides
    @SingleIn(AppScope::class)
    fun provideAppLock(preferences: Preferences): AppLock = AppLock(preferences, System::currentTimeMillis)

    @Provides
    @SingleIn(AppScope::class)
    fun provideSettingsUnlockPrompt(appLock: AppLock): SettingsUnlockPrompt = SettingsUnlockPrompt(appLock)

    // The settings ask the same prompt the activity attaches to.
    @Provides
    fun provideSettingsAuthenticator(prompt: SettingsUnlockPrompt): SettingsAuthenticator = prompt
}
