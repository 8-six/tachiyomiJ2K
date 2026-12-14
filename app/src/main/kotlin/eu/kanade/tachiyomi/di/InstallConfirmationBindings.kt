package eu.kanade.tachiyomi.di

import android.app.Application
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import eu.kanade.tachiyomi.extension.InstallConfirmationNotifier
import eu.kanade.tachiyomi.extension.install.AndroidInstallConfirmationNotifier

@BindingContainer
@ContributesTo(AppScope::class)
object InstallConfirmationBindings {
    @Provides
    fun provideConfirmationNotifier(application: Application): InstallConfirmationNotifier =
        AndroidInstallConfirmationNotifier(application)
}
