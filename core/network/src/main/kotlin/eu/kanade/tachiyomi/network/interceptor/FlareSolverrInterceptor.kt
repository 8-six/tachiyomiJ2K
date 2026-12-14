@file:Suppress("MissingUseCall") // OkHttp owns the response an interceptor returns.

package eu.kanade.tachiyomi.network.interceptor

import eu.kanade.tachiyomi.network.AndroidCookieJar
import eu.kanade.tachiyomi.network.CLOUDFLARE_COOKIE_NAME
import eu.kanade.tachiyomi.network.isCloudflareChallenge
import eu.kanade.tachiyomi.network.isHeaderValueChar
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import okhttp3.Cookie
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okio.Buffer
import org.jsoup.Jsoup
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.logging.Level
import java.util.logging.Logger

/**
 * Solves Cloudflare challenges through a user provided FlareSolverr instance.
 *
 * It sits closer to the network than [CloudflareInterceptor], so when FlareSolverr is disabled, unreachable or
 * fails to solve the challenge the original response is passed through untouched and the built-in solver takes over.
 */
class FlareSolverrInterceptor(
    private val cookieManager: AndroidCookieJar,
    private val enabled: () -> Boolean,
    private val serverUrl: () -> String,
    private val timeoutSeconds: () -> Int,
) : Interceptor {
    private val client = newClient(readTimeoutSeconds = DEFAULT_SOLVE_READ_TIMEOUT_SECONDS)

    // cf_clearance is bound to the user agent that solved it, so keep it per host instead of changing the global one.
    private val solvedUserAgents = ConcurrentHashMap<String, String>()

    private val lock = Any()

    override fun intercept(chain: Interceptor.Chain): Response {
        var request = chain.request()

        if (!enabled()) {
            return chain.proceed(request)
        }

        solvedUserAgents[request.url.host]?.let { userAgent ->
            request = request.newBuilder().header(name = USER_AGENT, value = userAgent).build()
        }

        val response = chain.proceed(request)

        return if (!isChallenge(response)) {
            response
        } else {
            retryChallenge(chain, request, response)
        }
    }

    // Only one solve runs at a time. A request waiting behind another solve reuses its clearance cookie.
    private fun solveOnce(
        request: Request,
        oldClearance: Cookie?,
    ): String? =
        synchronized(lock) {
            val current = clearance(request.url)
            val knownUserAgent = solvedUserAgents[request.url.host]

            if (current != null && current.value != oldClearance?.value && knownUserAgent != null) {
                return knownUserAgent
            }

            val solution =
                solve(
                    client = client,
                    serverUrl = serverUrl(),
                    targetUrl = request.url.toString(),
                    timeoutSeconds = timeoutSeconds(),
                    cookies = cookieManager.get(request.url).filterNot { it.name == CLOUDFLARE_COOKIE_NAME },
                ) ?: return null

            val applicableCookies = solution.cookies.filter { it.matches(request.url) }

            if (applicableCookies.none { it.name == CLOUDFLARE_COOKIE_NAME }) {
                throw IOException("FlareSolverr returned no clearance cookie")
            }

            cookieManager.saveFromResponse(request.url, applicableCookies)
            solvedUserAgents[request.url.host] = solution.userAgent
            solution.userAgent
        }

    private fun clearance(url: HttpUrl) = cookieManager.get(url).firstOrNull { it.name == CLOUDFLARE_COOKIE_NAME }

    private fun retryChallenge(
        chain: Interceptor.Chain,
        request: Request,
        response: Response,
    ): Response {
        val oldClearance = clearance(request.url)
        val solvedUserAgent =
            try {
                solveOnce(request, oldClearance)
            } catch (e: IOException) {
                logger.log(Level.WARNING, "FlareSolverr failed, falling back to the built-in solver", e)
                // The built-in solver must run under the original user agent.
                solvedUserAgents.remove(request.url.host)
                null
            }

        if (solvedUserAgent == null) {
            return response
        }

        response.close()

        return chain.proceed(request.newBuilder().header(name = USER_AGENT, value = solvedUserAgent).build())
    }

    // Only real challenges, not geo/IP blocks that a solver can't fix.
    private fun isChallenge(response: Response): Boolean {
        if (!isCloudflareChallenge(response)) {
            return false
        }

        val body = response.peekBody(CHALLENGE_BODY_LIMIT_BYTES).string()
        val document = Jsoup.parse(body, response.request.url.toString())

        return document.getElementById("challenge-error-title") != null ||
            document.getElementById("challenge-error-text") != null
    }

    data class Solution(
        val userAgent: String,
        val cookies: List<Cookie>,
    )

    companion object {
        private const val USER_AGENT = "User-Agent"
        private const val CONNECT_TIMEOUT_SECONDS = 10L
        private const val CALL_TIMEOUT_EXTRA_SECONDS = 30L
        private const val DEFAULT_SOLVE_READ_TIMEOUT_SECONDS = 150L
        private const val MILLIS_PER_SECOND = 1_000
        private const val MAX_RESPONSE_BYTES = 1024L * 1024
        private const val CHALLENGE_BODY_LIMIT_BYTES = 1024L * 1024
        private val JSON = "application/json; charset=utf-8".toMediaType()
        private val json = Json { ignoreUnknownKeys = true }
        private val logger = Logger.getLogger(FlareSolverrInterceptor::class.java.name)

        private fun newClient(readTimeoutSeconds: Long) =
            OkHttpClient
                .Builder()
                .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .readTimeout(readTimeoutSeconds, TimeUnit.SECONDS)
                .callTimeout(readTimeoutSeconds + CALL_TIMEOUT_EXTRA_SECONDS, TimeUnit.SECONDS)
                // A redirect could forward the target's cookies in the POST body to another origin.
                .followRedirects(false)
                .followSslRedirects(false)
                .build()

        private fun endpoint(serverUrl: String): String =
            serverUrl.trim().trimEnd('/').let { if (it.endsWith("/v1")) it else "$it/v1" }

        @Suppress("UnnamedParameterUse") // The JsonObjectBuilder.put overloads share the key/value names across types.
        private fun buildRequestBody(
            targetUrl: String,
            timeoutSeconds: Int,
            cookies: List<Cookie>,
        ) = buildJsonObject {
            put("cmd", "request.get")
            put("url", targetUrl)
            put("maxTimeout", timeoutSeconds * MILLIS_PER_SECOND)
            put("returnOnlyCookies", true)

            if (cookies.isNotEmpty()) {
                put(
                    "cookies",
                    buildJsonArray {
                        for (cookie in cookies) {
                            add(
                                buildJsonObject {
                                    put("name", cookie.name)
                                    put("value", cookie.value)
                                },
                            )
                        }
                    },
                )
            }
        }.toString().toRequestBody(JSON)

        private fun readBody(response: Response): String {
            val source = response.body.source()
            val buffer = Buffer()
            var total = 0L

            while (total <= MAX_RESPONSE_BYTES) {
                val read = source.read(buffer, MAX_RESPONSE_BYTES + 1 - total)

                if (read == -1L) {
                    return buffer.readUtf8()
                }

                total += read
            }

            throw IOException("FlareSolverr response is larger than $MAX_RESPONSE_BYTES bytes")
        }

        private fun readRoot(response: Response): JsonObject {
            val payload = readBody(response)

            return try {
                json.parseToJsonElement(payload).jsonObject
            } catch (e: IllegalArgumentException) {
                throw IOException("FlareSolverr returned HTTP ${response.code}", e)
            }
        }

        private fun parseSolution(
            root: JsonObject,
            targetUrl: String,
        ): Solution? {
            val solution = root["solution"] as? JsonObject
            val userAgent =
                (solution?.get("userAgent") as? JsonPrimitive)?.contentOrNull?.takeIf { value ->
                    value.isNotBlank() && value.all { it.isHeaderValueChar() }
                }

            return if (solution == null || userAgent == null) {
                null
            } else {
                val host = targetUrl.toHttpUrlOrNull()?.host.orEmpty()
                val cookies =
                    (solution["cookies"] as? JsonArray).orEmpty().mapNotNull { element ->
                        (element as? JsonObject)?.let { parseCookie(it, host) }
                    }

                Solution(userAgent = userAgent, cookies = cookies)
            }
        }

        private fun parseCookie(
            obj: JsonObject,
            fallbackHost: String,
        ): Cookie? {
            val name = (obj["name"] as? JsonPrimitive)?.takeIf { it.isString }?.content
            val value = (obj["value"] as? JsonPrimitive)?.takeIf { it.isString }?.content

            if (name.isNullOrBlank() || value == null) {
                return null
            }

            val domain =
                (obj["domain"] as? JsonPrimitive)
                    ?.takeIf { it.isString }
                    ?.content
                    .orEmpty()
                    .trimStart('.')
                    .ifEmpty { fallbackHost }

            // FlareSolverr v3 reports "expiry", v2 reports "expires" (epoch seconds).
            val expiry =
                ((obj["expiry"] ?: obj["expires"]) as? JsonPrimitive)
                    ?.contentOrNull
                    ?.toDoubleOrNull()
                    ?.toLong()
            val path = (obj["path"] as? JsonPrimitive)?.takeIf { it.isString }?.content ?: "/"
            val isSecure = (obj["secure"] as? JsonPrimitive)?.contentOrNull == "true"
            val isHttpOnly = (obj["httpOnly"] as? JsonPrimitive)?.contentOrNull == "true"

            return try {
                val builder =
                    Cookie
                        .Builder()
                        .name(name)
                        .value(value)
                        .domain(domain)
                        .path(path)
                        .apply {
                            if (expiry != null && expiry > 0) expiresAt(expiry * MILLIS_PER_SECOND)
                            if (isSecure) secure()
                            if (isHttpOnly) httpOnly()
                        }

                builder.build()
            } catch (_: IllegalArgumentException) {
                null
            }
        }

        /**
         * Asks FlareSolverr to open [targetUrl]. Returns null if the response carries no solution, throws if the
         * server is unreachable or reports an error.
         */
        fun solve(
            client: OkHttpClient,
            serverUrl: String,
            targetUrl: String,
            timeoutSeconds: Int,
            cookies: List<Cookie> = emptyList(),
        ): Solution? {
            val base = endpoint(serverUrl).toHttpUrlOrNull() ?: throw IOException("Invalid FlareSolverr URL")
            val body = buildRequestBody(targetUrl, timeoutSeconds, cookies)

            val call =
                client.newCall(
                    Request
                        .Builder()
                        .url(base)
                        .post(body)
                        .build(),
                )

            return call.execute().use { response ->
                val root = readRoot(response)

                if ((root["status"] as? JsonPrimitive)?.contentOrNull != "ok") {
                    val message = (root["message"] as? JsonPrimitive)?.contentOrNull ?: "FlareSolverr error"

                    throw IOException(message)
                }

                parseSolution(root, targetUrl)
            }
        }

        /**
         * Runs a real solve against a Cloudflare protected page and returns the user agent FlareSolverr used.
         */
        fun test(
            serverUrl: String,
            timeoutSeconds: Int,
        ): String {
            val solution =
                solve(
                    client = newClient(readTimeoutSeconds = timeoutSeconds + CALL_TIMEOUT_EXTRA_SECONDS),
                    serverUrl = serverUrl,
                    targetUrl = "https://www.google.com/",
                    timeoutSeconds = timeoutSeconds,
                ) ?: throw IOException("No solution returned")

            return solution.userAgent
        }
    }
}
