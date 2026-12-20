package eu.kanade.tachiyomi.data.network

import android.app.Application
import coil3.SingletonImageLoader
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.di.IoDispatcher
import eu.kanade.tachiyomi.feature.settings.state.AdvancedDataCleaner
import eu.kanade.tachiyomi.network.AndroidCookieJar
import eu.kanade.tachiyomi.network.NetworkHelper
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** Clears the network client's cookies and Coil's cover caches for Settings > Advanced. */
@Inject
@ContributesBinding(AppScope::class)
class AppAdvancedDataCleaner(
    private val application: Application,
    private val network: NetworkHelper,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : AdvancedDataCleaner {
    override suspend fun clearCookies() {
        withContext(ioDispatcher) { (network.cookieJar as? AndroidCookieJar)?.removeAll() }
    }

    override suspend fun clearCoverCache() {
        val loader = SingletonImageLoader.get(application)

        loader.memoryCache?.clear()
        withContext(ioDispatcher) { loader.diskCache?.clear() }
    }
}
