package eu.kanade.tachiyomi.data.network

import android.webkit.CookieManager
import android.webkit.WebStorage
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.di.MainDispatcher
import eu.kanade.tachiyomi.feature.settings.state.WebViewDataCleaner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.logging.Level
import java.util.logging.Logger
import kotlin.coroutines.resume

/**
 * J2K's Clear WebView data: the cookies, which OkHttp shares with the WebView, and every site's web storage. The
 * WebView APIs run on the main thread. Nothing here logs a cookie or a stored value.
 */
@Inject
@ContributesBinding(AppScope::class)
class AndroidWebViewDataCleaner(
    @param:MainDispatcher private val mainDispatcher: CoroutineDispatcher,
) : WebViewDataCleaner {
    private val logger = Logger.getLogger(AndroidWebViewDataCleaner::class.java.name)

    // A device without a working WebView package throws from getInstance.
    @Suppress("TooGenericExceptionCaught")
    override suspend fun clear(): Boolean =
        withContext(mainDispatcher) {
            try {
                val cookies = CookieManager.getInstance()

                suspendCancellableCoroutine { continuation ->
                    cookies.removeAllCookies { continuation.resume(Unit) }
                }

                cookies.flush()
                WebStorage.getInstance().deleteAllData()
                true
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                logger.log(Level.WARNING, "Could not clear the WebView data: ${error.javaClass.name}")
                false
            }
        }
}
