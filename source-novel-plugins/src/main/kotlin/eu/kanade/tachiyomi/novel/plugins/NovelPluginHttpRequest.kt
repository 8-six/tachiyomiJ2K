package eu.kanade.tachiyomi.novel.plugins

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.Locale

internal fun parseRequestUrl(
    args: Array<Any?>,
    networkPolicy: NovelNetworkPolicy,
): HttpUrl {
    val url = requireNotNull(stringArg(args, 0, "URL").toHttpUrlOrNull()) { "Invalid URL" }

    validateRequestUrl(url, networkPolicy)

    return url
}

internal fun parseRequestMethod(args: Array<Any?>): String {
    val method = stringArg(args, 1, "method").uppercase(Locale.ROOT)

    require(METHOD_TOKEN.matches(method) && method !in FORBIDDEN_METHODS) { "Invalid HTTP method: $method" }

    return method
}

internal fun parseRequestHeaderArgs(args: Array<Any?>): List<Pair<String, String>> {
    val headersArg = args.getOrNull(2)

    if (headersArg == null) return emptyList()
    return parseRequestHeaders(requireNotNull(headersArg as? String) { "Headers must be a JSON string" })
}

internal fun parseRequestBody(args: Array<Any?>): ByteArray? {
    val body = args.getOrNull(3)?.let(NovelJsHost::bytesOf) ?: return null

    require(body.size <= MAX_REQUEST_BYTES) {
        "Request body larger than ${MAX_REQUEST_BYTES shr MEGABYTE_SHIFT} MB"
    }

    return body
}

internal fun buildRequest(
    url: HttpUrl,
    method: String,
    headers: List<Pair<String, String>>,
    body: ByteArray?,
): Request {
    val builder = Request.Builder().url(url)
    var contentType: MediaType? = null

    for ((name, value) in headers) {
        if (name.equals("content-type", ignoreCase = true)) {
            contentType = value.toMediaTypeOrNull()
            builder.header(name, value)
        } else {
            builder.addHeader(name, value)
        }
    }

    val requestBody =
        when {
            body != null && permitsRequestBody(method) -> body.toRequestBody(contentType)
            requiresRequestBody(method) -> ByteArray(0).toRequestBody(contentType)
            else -> null
        }

    builder.method(method, requestBody)

    return builder.build()
}

internal fun redirectRequest(
    request: Request,
    code: Int,
    target: HttpUrl,
): Request {
    val isSwitchToGet =
        when {
            code == HTTP_SEE_OTHER -> true
            code == HTTP_MOVED_PERMANENTLY || code == HTTP_FOUND -> request.method == "POST"
            else -> false
        }

    val builder = request.newBuilder().url(target)

    if (isSwitchToGet) {
        builder
            .method("GET", null)
            .removeHeader("Content-Type")
            .removeHeader("Content-Length")
            .removeHeader("Transfer-Encoding")
    }

    val isSameOrigin =
        request.url.scheme == target.scheme &&
            request.url.host == target.host &&
            request.url.port == target.port

    if (!isSameOrigin) {
        builder
            .removeHeader("Authorization")
            .removeHeader("Cookie")
            .removeHeader("Proxy-Authorization")
    }

    return builder.build()
}

internal fun validateRequestUrl(
    url: HttpUrl,
    networkPolicy: NovelNetworkPolicy,
) {
    require(url.scheme == "http" || url.scheme == "https") { "Unsupported URL scheme: ${url.scheme}" }
    require(url.username.isEmpty() && url.password.isEmpty()) { "Credentials in URLs are not allowed" }

    if (!networkPolicy.allows(url)) throw IOException("Host not reachable by plugins: ${url.host}")
}

private fun stringArg(
    args: Array<Any?>,
    index: Int,
    name: String,
): String = args.getOrNull(index) as? String ?: throw IllegalArgumentException("$name must be a string")

private fun permitsRequestBody(method: String): Boolean = method != "GET" && method != "HEAD"

private fun requiresRequestBody(method: String): Boolean = method in BODY_REQUIRED_METHODS

private const val MAX_REQUEST_BYTES = 8 shl 20
private const val MEGABYTE_SHIFT = 20
private const val HTTP_MOVED_PERMANENTLY = 301
private const val HTTP_FOUND = 302
private const val HTTP_SEE_OTHER = 303
private val BODY_REQUIRED_METHODS = setOf("POST", "PUT", "PATCH", "PROPPATCH", "REPORT")
private val FORBIDDEN_METHODS = setOf("CONNECT", "TRACE", "TRACK")
private val METHOD_TOKEN = Regex("""[!#$%&'*+.^_`|~0-9A-Z-]+""")
