package eu.kanade.tachiyomi.di

import android.app.Application
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.network.AndroidNetworkHelper
import eu.kanade.tachiyomi.network.ChallengeSolver
import eu.kanade.tachiyomi.network.DefaultNetworkConfig
import eu.kanade.tachiyomi.network.NetworkConfig
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.network.NoChallengeSolver
import kotlinx.serialization.json.Json

@BindingContainer
@ContributesTo(AppScope::class)
object NetworkBindings {
    @Provides
    fun provideNetworkConfig(): NetworkConfig = DefaultNetworkConfig

    @Provides
    fun provideChallengeSolver(): ChallengeSolver = NoChallengeSolver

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
