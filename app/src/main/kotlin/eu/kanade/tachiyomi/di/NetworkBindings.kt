package eu.kanade.tachiyomi.di

import android.app.Application
import androidx.preference.PreferenceManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.data.network.PreferencesNetworkConfig
import eu.kanade.tachiyomi.network.AndroidNetworkHelper
import eu.kanade.tachiyomi.network.ChallengeSolver
import eu.kanade.tachiyomi.network.NetworkConfig
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.network.WebViewChallengeSolver
import kotlinx.serialization.json.Json

@BindingContainer
@ContributesTo(AppScope::class)
object NetworkBindings {
    @Provides
    fun provideNetworkConfig(application: Application): NetworkConfig =
        PreferencesNetworkConfig(PreferenceManager.getDefaultSharedPreferences(application))

    @Provides
    fun provideChallengeSolver(application: Application): ChallengeSolver = WebViewChallengeSolver(application)

    @Provides
    @SingleIn(AppScope::class)
    fun provideNetworkHelper(
        application: Application,
        config: NetworkConfig,
        challengeSolver: ChallengeSolver,
    ): NetworkHelper = AndroidNetworkHelper(application, config, challengeSolver)

    @Provides
    @SingleIn(AppScope::class)
    fun provideJson(): Json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }
}
