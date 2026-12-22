package eu.kanade.tachiyomi.novel.runtime

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import okhttp3.Headers
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import java.io.File
import java.security.MessageDigest
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

// 8SIX -->

/**
 * Records the responses a plugin gets from its site into [dir], or replays them, so plugin tests run offline and
 * always see the same pages. Requests match by method, URL and body; when a plugin puts a timestamp in the URL,
 * the next unused response for the same path is used.
 */
class NovelFixtureInterceptor(
    private val dir: File,
    private val record: Boolean,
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
    private val entries: MutableList<Entry> =
        if (!record &&
            indexFile.isFile
        ) {
            json.decodeFromString(ListSerializer(Entry.serializer()), indexFile.readText()).toMutableList()
        } else {
            mutableListOf()
        }
    private val used = mutableSetOf<Int>()

    @Synchronized
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val body = request.body?.let { b -> Buffer().also(b::writeTo).readByteArray() } ?: ByteArray(0)
        val sha = sha1(body)
        if (record) {
            val response = chain.proceed(request)
            val bytes = response.body.bytes()
            val file = "%03d.gz".format(entries.size)
            dir.mkdirs()
            GZIPOutputStream(File(dir, file).outputStream()).use { it.write(bytes) }
            entries +=
                Entry(
                    request.method,
                    request.url.toString(),
                    sha,
                    response.request.url.toString(),
                    response.code,
                    response.headers.filter { (name, _) -> name.lowercase() in KEPT_HEADERS }.map { listOf(it.first, it.second) },
                    file,
                )
            indexFile.writeText(json.encodeToString(ListSerializer(Entry.serializer()), entries))
            return response.newBuilder().body(bytes.toResponseBody(response.body.contentType())).build()
        }
        val url = request.url.toString()
        val stripped = url.substringBefore('?')
        val index =
            entries.indices.firstOrNull {
                it !in used &&
                    entries[it].method == request.method &&
                    entries[it].url == url &&
                    entries[it].bodySha == sha
            }
                ?: entries.indices.firstOrNull { it !in used && entries[it].method == request.method && entries[it].url == url }
                ?: entries.indices.firstOrNull {
                    it !in used &&
                        entries[it].method == request.method &&
                        entries[it].url.substringBefore('?') == stripped
                }
                ?: entries.indices.firstOrNull { entries[it].method == request.method && entries[it].url == url }
                ?: throw java.io.IOException("No recorded response for ${request.method} $url")
        used += index
        val entry = entries[index]
        val bytes = GZIPInputStream(File(dir, entry.file).inputStream()).use { it.readBytes() }
        val headers = Headers.Builder().apply { entry.headers.forEach { add(it[0], it[1]) } }.build()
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

    private companion object {
        val json = Json { prettyPrint = true }
        val KEPT_HEADERS = setOf("content-type", "location", "set-cookie")

        fun sha1(bytes: ByteArray) = MessageDigest.getInstance("SHA-1").digest(bytes).joinToString("") { "%02x".format(it) }
    }
}
// 8SIX <--
