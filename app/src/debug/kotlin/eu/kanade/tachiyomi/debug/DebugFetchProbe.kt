package eu.kanade.tachiyomi.debug

import android.util.Log
import android.webkit.CookieManager
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

/** Fetches one URL with the app client and logs the result, so Cloudflare handling can be checked on a device. */
internal object DebugFetchProbe {
    private const val TAG = "TachiDebug"
    private val TITLE = Regex("<title>(.*?)</title>")

    fun run(
        client: OkHttpClient,
        url: String,
    ) {
        val started = System.currentTimeMillis()
        val elapsed = { System.currentTimeMillis() - started }

        Log.i(TAG, "fetch $url clearanceBefore=${hasClearance(url)}")

        try {
            val request = Request.Builder().url(url).build()

            client.newCall(request).execute().use { response ->
                val body = response.body.string()
                val title = TITLE.find(body)?.run { groupValues[1] }.orEmpty()

                Log.i(TAG, "fetch $url -> ${response.code} ${body.length} chars in ${elapsed()} ms")
                Log.i(TAG, "fetch clearanceAfter=${hasClearance(url)} title=$title")
            }
        } catch (e: IOException) {
            Log.e(TAG, "fetch $url failed after ${elapsed()} ms: $e cause=${e.cause?.toString() ?: "none"}", e)
        }
    }

    private fun hasClearance(url: String) =
        CookieManager
            .getInstance()
            .getCookie(url)
            .orEmpty()
            .let { "cf_clearance=" in it }
}
