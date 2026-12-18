package eu.kanade.tachiyomi.di

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.ui.security.AppLock

/** One app lock per process: J2K's lock state lives as long as the process, not an activity. */
@BindingContainer
@ContributesTo(AppScope::class)
object SecurityBindings {
    @Provides
    @SingleIn(AppScope::class)
    fun provideAppLock(preferences: Preferences): AppLock = AppLock(preferences, System::currentTimeMillis)
}
