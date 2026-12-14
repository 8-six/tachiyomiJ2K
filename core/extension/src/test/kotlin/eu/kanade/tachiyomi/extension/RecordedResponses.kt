// Response bodies belong to OkHttp; the caller closes them.
@file:Suppress("MissingUseCall")

package eu.kanade.tachiyomi.extension

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Headers
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import java.io.File
import java.io.IOException
import java.util.zip.GZIPInputStream

/** Replays the responses of `source-novel-plugins/src/test/resources/novel/plugins/<id>` (responses.json). */
class RecordedResponses(
    private val directory: File,
) : Interceptor {
    private val entries: List<JsonObject> =
        Json.parseToJsonElement(File(directory, "responses.json").readText()).jsonArray.map { entry ->
            entry.jsonObject
        }
    private val used = mutableSetOf<Int>()

    @Synchronized
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val url = request.url.toString()
        val matches =
            entries.indices.filter { index ->
                entries[index].text("method") == request.method && entries[index].text("url") == url
            }

        val index =
            matches.firstOrNull { it !in used } ?: matches.firstOrNull() ?: throw IOException("No recording: $url")
        val entry = entries[index]
        val body = GZIPInputStream(File(directory, entry.text("file")).inputStream()).use { it.readBytes() }
        val headers = Headers.Builder()

        used += index

        for (pair in entry.getValue("headers").jsonArray) {
            headers.add(name = pair.jsonArray[0].jsonPrimitive.content, value = pair.jsonArray[1].jsonPrimitive.content)
        }

        val recorded = headers.build()

        return Response
            .Builder()
            .request(request.newBuilder().url(entry.text("finalUrl")).build())
            .protocol(Protocol.HTTP_1_1)
            .code(entry.getValue("status").jsonPrimitive.int)
            .message("Recorded")
            .headers(recorded)
            .body(body.toResponseBody(recorded["Content-Type"]?.toMediaTypeOrNull()))
            .build()
    }

    private fun JsonObject.text(key: String): String = getValue(key).jsonPrimitive.content
}
