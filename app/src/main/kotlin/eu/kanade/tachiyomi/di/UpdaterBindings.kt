package eu.kanade.tachiyomi.di

import android.os.Build
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.data.updater.AppUpdateCheck
import eu.kanade.tachiyomi.data.updater.AppUpdatePolicy
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.updater.AppUpdateChecker
import eu.kanade.tachiyomi.updater.AppUpdateDownloader
import eu.kanade.tachiyomi.updater.InstalledApp
import kotlinx.coroutines.CoroutineDispatcher

@BindingContainer
@ContributesTo(AppScope::class)
object UpdaterBindings {
    @Provides
    fun provideAppUpdateDownloader(
        network: NetworkHelper,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): AppUpdateDownloader = AppUpdateDownloader(client = network.client, ioDispatcher = ioDispatcher)

    // One instance, so the dialog, the About row and the workers share the update and its download.
    @Provides
    @SingleIn(AppScope::class)
    fun provideAppUpdateCheck(
        network: NetworkHelper,
        preferences: Preferences,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): AppUpdateCheck {
        val checker by lazy { AppUpdateChecker(client = network.client, ioDispatcher = ioDispatcher) }
        val installed =
            InstalledApp(
                versionName = BuildConfig.VERSION_NAME,
                commitSha = BuildConfig.COMMIT_SHA,
                buildTime = BuildConfig.BUILD_TIME,
                abis = Build.SUPPORTED_ABIS.toList(),
            )

        return AppUpdateCheck(
            source = { channel -> checker.check(installed, channel) },
            lastCheck = preferences.lastAppCheck(),
            channel = { AppUpdatePolicy.channelFor(BuildConfig.APPLICATION_ID, preferences) },
            clock = System::currentTimeMillis,
        )
    }
}
