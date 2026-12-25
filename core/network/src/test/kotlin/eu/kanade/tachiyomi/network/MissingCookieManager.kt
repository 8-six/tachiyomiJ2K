package eu.kanade.tachiyomi.network

import android.util.AndroidRuntimeException
import android.webkit.CookieManager
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements

/** A phone whose WebView package is missing, disabled or being updated. */
@Implements(CookieManager::class)
object MissingCookieManager {
    @JvmStatic
    @Implementation
    fun getInstance(): CookieManager = throw AndroidRuntimeException("No WebView installed")
}
