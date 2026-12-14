package eu.kanade.tachiyomi.novel.plugins

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import okhttp3.Headers
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.Locale
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

// Response bodies are owned by OkHttp and these short-lived buffers are closed or GC-collected after the call.

/**
 * Records the responses a plugin gets from its site into [dir], or replays them, so plugin tests run offline and
 * always see the same pages. Requests match by method, URL and body; when a plugin puts a timestamp in the URL,
 * the next unused response for the same path is used.
 */
@Suppress("MissingUseCall")
class NovelFixtureInterceptor(
    private val dir: File,
    private val isRecording: Boolean,
) : Interceptor {
    @Serializable
    data class Entry(
        val method: String,
        val url: String,
        val bodySha: String,
        val finalUrl: String,
        val status: Int,
        val headers: List<List<String>>,
        val file: String,
    )

    private val indexFile = File(dir, "responses.json")
    private val entries: MutableList<Entry> = loadEntries()
    private val used = mutableSetOf<Int>()

    private fun loadEntries(): MutableList<Entry> =
        if (!isRecording && indexFile.isFile) {
            json.decodeFromString(ListSerializer(Entry.serializer()), indexFile.readText()).toMutableList()
        } else {
            mutableListOf()
        }

    @Synchronized
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val requestBody = request.body
        val body =
            if (requestBody == null) {
                ByteArray(0)
            } else {
                Buffer().use { buffer ->
                    requestBody.writeTo(buffer)
                    buffer.readByteArray()
                }
            }

        val sha = sha1(body)

        return if (isRecording) record(chain, request, sha) else playback(request, sha)
    }

    private fun record(
        chain: Interceptor.Chain,
        request: Request,
        sha: String,
    ): Response {
        val response = chain.proceed(request)
        val bytes = response.body.bytes()
        val file = "%03d.gz".format(Locale.ROOT, entries.size)

        dir.mkdirs()
        GZIPOutputStream(File(dir, file).outputStream()).use { it.write(bytes) }
        val keptHeaders =
            response.headers
                .filter { (name, _) -> name.lowercase(Locale.ROOT) in KEPT_HEADERS }
                .map { header -> listOf(header.first, header.second) }

        entries +=
            Entry(
                method = request.method,
                url = request.url.toString(),
                bodySha = sha,
                finalUrl = response.request.url.toString(),
                status = response.code,
                headers = keptHeaders,
                file = file,
            )
        indexFile.writeText(json.encodeToString(ListSerializer(Entry.serializer()), entries))

        return response.newBuilder().body(bytes.toResponseBody(response.body.contentType())).build()
    }

    private fun playback(
        request: Request,
        sha: String,
    ): Response {
        val url = request.url.toString()
        val stripped = url.substringBefore('?')
        val index =
            findEntry(
                method = request.method,
                sha = sha,
                url = url,
                stripped = stripped,
            )

        used += index
        val entry = entries[index]
        val bytes = GZIPInputStream(File(dir, entry.file).inputStream()).use { it.readBytes() }
        val headerBuilder = Headers.Builder()

        entry.headers.forEach { header -> headerBuilder.add(name = header[0], value = header[1]) }
        val headers = headerBuilder.build()

        return Response
            .Builder()
            .request(request.newBuilder().url(entry.finalUrl).build())
            .protocol(Protocol.HTTP_1_1)
            .code(entry.status)
            .message("Recorded")
            .headers(headers)
            .body(bytes.toResponseBody(headers["Content-Type"]?.toMediaTypeOrNull()))
            .build()
    }

    private fun findEntry(
        method: String,
        sha: String,
        url: String,
        stripped: String,
    ): Int =
        entries.indices.firstOrNull { index ->
            index !in used &&
                entries[index].method == method &&
                entries[index].url == url &&
                entries[index].bodySha == sha
        }
            ?: entries.indices.firstOrNull { index ->
                index !in used && entries[index].method == method && entries[index].url == url
            }
            ?: entries.indices.firstOrNull { index ->
                index !in used &&
                    entries[index].method == method &&
                    entries[index].url.substringBefore('?') == stripped
            }
            ?: entries.indices.firstOrNull { index ->
                entries[index].method == method && entries[index].url == url
            }
            ?: throw IOException("No recorded response for $method $url")

    private companion object {
        val json = Json { prettyPrint = true }
        val KEPT_HEADERS = setOf("content-type", "location", "set-cookie")

        fun sha1(bytes: ByteArray): String =
            MessageDigest.getInstance("SHA-1").digest(bytes).joinToString("") { byte ->
                "%02x".format(Locale.ROOT, byte)
            }
    }
}
