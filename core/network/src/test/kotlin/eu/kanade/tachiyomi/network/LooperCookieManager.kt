package eu.kanade.tachiyomi.network

import android.os.Looper
import android.webkit.CookieManager
import android.webkit.RoboCookieManager
import android.webkit.ValueCallback
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements

/** As the WebView's own: a callback has to come back to a thread that can run it. */
@Implements(CookieManager::class)
object LooperCookieManager {
    private val manager =
        object : RoboCookieManager() {
            override fun removeAllCookies(callback: ValueCallback<Boolean>?) {
                check(callback == null || Looper.myLooper() != null) { "A callback needs a thread with a looper" }

                super.removeAllCookies(callback)
            }
        }

    @JvmStatic
    @Implementation
    fun getInstance(): CookieManager = manager
}
