package eu.kanade.tachiyomi.novel.plugins

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import java.io.IOException
import java.util.Locale

internal fun parseRequestHeaders(headersJson: String): List<Pair<String, String>> {
    val element = requireNotNull(parseJsonOrNull(headersJson)) { "Invalid headers" }
    val array = requireNotNull(element as? JsonArray) { "Headers must be an array" }

    if (array.size > MAX_REQUEST_HEADERS) throw IOException("Too many request headers")
    var chars = 0
    val headers = ArrayList<Pair<String, String>>(array.size)

    for (entry in array) {
        val (name, value) = parseHeader(entry)

        chars += name.length + value.length

        if (chars > MAX_HEADER_CHARS) throw IOException("Request headers too large")
        if (name.lowercase(Locale.ROOT) in DROPPED_REQUEST_HEADERS) continue
        headers += name to value
    }

    return headers
}

private fun parseJsonOrNull(text: String): JsonElement? =
    try {
        novelJson.parseToJsonElement(text)
    } catch (_: SerializationException) {
        null
    }

private fun parseHeader(entry: JsonElement): Pair<String, String> {
    val pair = entry as? JsonArray

    require(pair != null && pair.size == HEADER_PAIR_SIZE) { "Header must be a name and a value" }
    val name = requireNotNull(jsonString(pair[0])) { "Header name must be a string" }
    val value = requireNotNull(jsonString(pair[1])) { "Header value must be a string" }

    require(HEADER_TOKEN.matches(name)) { "Invalid header name: $name" }
    require(name.length <= MAX_HEADER_NAME_CHARS && value.length <= MAX_HEADER_VALUE_CHARS) { "Header too large" }
    require('\r' !in value && '\n' !in value && '\u0000' !in value) { "Invalid header value" }

    return name to value
}

private fun jsonString(element: JsonElement?): String? {
    val primitive = element as? JsonPrimitive ?: return null

    return if (primitive.isString) primitive.content else null
}

private const val HEADER_PAIR_SIZE = 2
private const val MAX_REQUEST_HEADERS = 128
private const val MAX_HEADER_CHARS = 64 shl 10
private const val MAX_HEADER_NAME_CHARS = 256
private const val MAX_HEADER_VALUE_CHARS = 8 shl 10

private val DROPPED_REQUEST_HEADERS =
    setOf(
        "accept-encoding",
        "connection",
        "content-length",
        "expect",
        "host",
        "keep-alive",
        "proxy-connection",
        "te",
        "trailer",
        "transfer-encoding",
        "upgrade",
    )
private val HEADER_TOKEN = Regex("""[!#$%&'*+.^_`|~0-9A-Za-z-]+""")
