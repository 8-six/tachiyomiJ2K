package eu.kanade.tachiyomi.novel.plugins

import com.dokar.quickjs.binding.JsObject
import com.dokar.quickjs.binding.toJsObject
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Headers
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resumeWithException

@OptIn(ExperimentalUnsignedTypes::class)
internal class NovelPluginHttp(
    pluginId: String,
    client: OkHttpClient,
    cookies: NovelPluginCookies,
    private val networkPolicy: NovelNetworkPolicy,
) {
    private val fetchSemaphore = Semaphore(MAX_CONCURRENT_FETCHES)
    private val httpClient =
        createPluginHttpClient(
            pluginId = pluginId,
            client = client,
            cookieStore = cookies,
            networkPolicy = networkPolicy,
        )

    private val inFlight = ConcurrentHashMap.newKeySet<AtomicReference<Call?>>()

    suspend fun fetch(args: Array<Any?>): JsObject = fetchSemaphore.withPermit { fetchPermitted(args) }

    /** Reads block their thread, so a timeout or a close has to cancel the calls from outside. */
    fun cancelInFlight() {
        inFlight.forEach { active -> active.get()?.cancel() }
    }

    private suspend fun fetchPermitted(args: Array<Any?>): JsObject {
        val url = parseRequestUrl(args, networkPolicy)
        val method = parseRequestMethod(args)
        val headers = parseRequestHeaderArgs(args)
        val body = parseRequestBody(args)
        val isManualRedirect = args.getOrNull(4) == true
        val request =
            buildRequest(
                url = url,
                method = method,
                headers = headers,
                body = body,
            )
        val activeCall = AtomicReference<Call?>()

        inFlight += activeCall

        try {
            val (response, isRedirected) = execute(request, isManualRedirect, activeCall)

            response.use { result ->
                val bytes = readLimited(result.body)
                val meta = responseMeta(result, isRedirected)

                return mapOf("meta" to meta.toString(), "body" to bytes.asUByteArray()).toJsObject()
            }
        } finally {
            inFlight -= activeCall
        }
    }

    // The caller closes the returned response.
    @Suppress("MissingUseCall")
    private suspend fun execute(
        initial: Request,
        isManualRedirect: Boolean,
        activeCall: AtomicReference<Call?>,
    ): Pair<Response, Boolean> {
        var request = initial
        var redirects = 0
        var isRedirected = false

        while (true) {
            val call = httpClient.newCall(request)

            activeCall.set(call)
            val response = call.await()
            val code = response.code
            val location = response.header("Location")

            if (!isManualRedirect && code in REDIRECT_CODES && location != null) {
                response.close()

                if (redirects >= MAX_REDIRECTS) throw IOException("Too many redirects")
                val target = requireNotNull(request.url.resolve(location)) { "Invalid redirect URL" }

                validateRequestUrl(target, networkPolicy)
                request =
                    redirectRequest(
                        request = request,
                        code = code,
                        target = target,
                    )
                redirects++
                isRedirected = true
                continue
            }

            return response to isRedirected
        }
    }

    private fun responseMeta(
        result: Response,
        isRedirected: Boolean,
    ): JsonObject =
        buildJsonObject {
            put(key = "status", value = result.code)
            put(key = "statusText", value = result.message)
            put(key = "url", value = result.request.url.toString())
            put(key = "redirected", value = isRedirected)
            put(key = "headers", element = responseHeaders(result.headers))
        }

    private fun responseHeaders(headers: Headers): JsonArray {
        if (headers.size > MAX_RESPONSE_HEADERS) throw IOException("Too many response headers")
        var chars = 0

        return buildJsonArray {
            for ((name, value) in headers) {
                chars += name.length + value.length

                if (chars > MAX_HEADER_CHARS) throw IOException("Response headers too large")
                add(
                    buildJsonArray {
                        add(name)
                        add(value)
                    },
                )
            }
        }
    }

    private fun readLimited(body: ResponseBody): ByteArray {
        val length = body.contentLength()

        if (length > MAX_RESPONSE_BYTES) {
            throw IOException("Response larger than ${MAX_RESPONSE_BYTES shr MEGABYTE_SHIFT} MB")
        }

        val out = ByteArrayOutputStream(if (length > 0) length.toInt() else INITIAL_BUFFER_BYTES)
        val buffer = ByteArray(COPY_BUFFER_BYTES)

        body.byteStream().use { input ->
            while (true) {
                val read = input.read(buffer)

                if (read < 0) break

                if (out.size() + read > MAX_RESPONSE_BYTES) {
                    throw IOException("Response larger than ${MAX_RESPONSE_BYTES shr MEGABYTE_SHIFT} MB")
                }

                out.write(buffer, 0, read)
            }
        }

        return out.toByteArray()
    }

    private suspend fun Call.await(): Response =
        suspendCancellableCoroutine { continuation ->
            continuation.invokeOnCancellation { cancel() }
            enqueue(
                object : Callback {
                    override fun onResponse(
                        call: Call,
                        response: Response,
                    ) {
                        if (!continuation.isActive) {
                            response.close()

                            return
                        }

                        continuation.resume(response) { _, value, _ -> value.close() }
                    }

                    override fun onFailure(
                        call: Call,
                        e: IOException,
                    ) {
                        if (continuation.isActive) continuation.resumeWithException(e)
                    }
                },
            )
        }

    private companion object {
        const val MAX_RESPONSE_BYTES = NovelJsHost.MAX_RESPONSE_BYTES
        const val MAX_RESPONSE_HEADERS = 256
        const val MAX_HEADER_CHARS = 64 shl 10
        const val MAX_REDIRECTS = 10
        const val MAX_CONCURRENT_FETCHES = 4
        const val INITIAL_BUFFER_BYTES = 8 shl 10
        const val COPY_BUFFER_BYTES = 8 shl 10
        const val MEGABYTE_SHIFT = 20
        const val HTTP_MOVED_PERMANENTLY = 301
        const val HTTP_FOUND = 302
        const val HTTP_SEE_OTHER = 303
        const val HTTP_TEMPORARY_REDIRECT = 307
        const val HTTP_PERMANENT_REDIRECT = 308
        val REDIRECT_CODES =
            setOf(
                HTTP_MOVED_PERMANENTLY,
                HTTP_FOUND,
                HTTP_SEE_OTHER,
                HTTP_TEMPORARY_REDIRECT,
                HTTP_PERMANENT_REDIRECT,
            )
    }
}
