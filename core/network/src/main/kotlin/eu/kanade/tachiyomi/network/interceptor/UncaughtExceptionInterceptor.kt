@file:Suppress("MissingUseCall") // OkHttp owns the response an interceptor returns.

package eu.kanade.tachiyomi.network.interceptor

import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

/**
 * Catches any uncaught exceptions from later in the chain and rethrows as a non-fatal
 * IOException to avoid catastrophic failure.
 *
 * This should be the first interceptor in the client.
 *
 * See https://square.github.io/okhttp/4.x/okhttp/okhttp3/-interceptor/
 */
class UncaughtExceptionInterceptor : Interceptor {
    @Suppress("TooGenericExceptionCaught") // OkHttp only treats IOException as a failed call.
    override fun intercept(chain: Interceptor.Chain): Response =
        try {
            chain.proceed(chain.request())
        } catch (e: IOException) {
            // Already a failed call; its type says why, as a tracker's rejected login does.
            throw e
        } catch (e: Exception) {
            throw IOException(e)
        } catch (e: LinkageError) {
            // An extension's own interceptor that does not fit this app.
            throw IOException(e)
        }
}
