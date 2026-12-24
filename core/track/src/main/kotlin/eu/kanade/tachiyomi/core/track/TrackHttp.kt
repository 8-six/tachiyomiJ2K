package eu.kanade.tachiyomi.core.track

import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import java.io.IOException
import kotlin.coroutines.resumeWithException

/** The JSON the trackers answer with: unknown fields are expected, so they're ignored. */
val TrackJson: Json =
    Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
        encodeDefaults = true
    }

val JsonMediaType: MediaType = "application/json; charset=utf-8".toMediaType()

// No tracker answers anywhere near this much; a larger body is a broken or hostile server.
private const val MAX_RESPONSE_BYTES = 8L * 1024 * 1024

private const val HTTP_UNAUTHORIZED = 401

/**
 * Runs the call without blocking a thread and cancels it when the coroutine is cancelled. The body, up to [maxBytes]
 * and one more to tell a larger one, is read on OkHttp's thread: the caller can be on the main one, where Android
 * refuses the network.
 */
@Suppress("MissingUseCall") // The caller closes what it is given.
suspend fun Call.await(maxBytes: Long = MAX_RESPONSE_BYTES): Response =
    suspendCancellableCoroutine { continuation ->
        enqueue(
            object : Callback {
                override fun onResponse(
                    call: Call,
                    response: Response,
                ) {
                    val read =
                        try {
                            response.readAhead(maxBytes)
                        } catch (e: IOException) {
                            continuation.resumeWithException(e)

                            return
                        }

                    continuation.resume(read) { _, value, _ -> value.close() }
                }

                override fun onFailure(
                    call: Call,
                    e: IOException,
                ) {
                    continuation.resumeWithException(e)
                }
            },
        )
        continuation.invokeOnCancellation { cancel() }
    }

@Suppress("MissingUseCall") // The source belongs to the response, which `use` closes; the copy is in memory.
private fun Response.readAhead(maxBytes: Long): Response =
    use {
        val source = body.source()
        val limit = maxBytes + 1

        source.request(limit)

        val bytes = source.buffer.readByteString(byteCount = minOf(a = source.buffer.size, b = limit))

        newBuilder().body(bytes.toResponseBody(body.contentType())).build()
    }

/**
 * Runs [request] for the tracker [syncId] and returns the response if it is a success. A 401 is
 * [TrackerException.Unauthorized] and any other failure is [TrackerException.Http]; the response is
 * closed in both cases. [maxBytes] is what [await] takes of the body.
 */
@Suppress("MissingUseCall") // A success is returned open for the caller; bodyText and parseAs close it.
suspend fun OkHttpClient.awaitSuccess(
    syncId: Int,
    request: Request,
    maxBytes: Long = MAX_RESPONSE_BYTES,
): Response {
    val response = newCall(request).await(maxBytes)

    if (!response.isSuccessful) {
        response.close()

        throw if (response.code == HTTP_UNAUTHORIZED) {
            TrackerException.Unauthorized(syncId)
        } else {
            TrackerException.Http(syncId, response.code)
        }
    }

    return response
}

/** The body as text, closing the response. Bodies larger than the trackers ever send are refused. */
@Suppress("MissingUseCall") // The source belongs to the response, which `use` closes.
fun Response.bodyText(syncId: Int): String =
    use {
        val source = body.source()

        if (source.request(MAX_RESPONSE_BYTES + 1)) {
            throw TrackerException.InvalidResponse(syncId)
        }

        source.buffer.readUtf8()
    }

/** The body decoded as [T], closing the response. A body that doesn't decode is [TrackerException.InvalidResponse]. */
inline fun <reified T> Response.parseAs(syncId: Int): T {
    val text = bodyText(syncId)

    return try {
        TrackJson.decodeFromString<T>(text)
    } catch (_: IllegalArgumentException) {
        // The decoder's message quotes the body, which can hold a token: keep it out of logs.
        throw TrackerException.InvalidResponse(syncId)
    }
}
