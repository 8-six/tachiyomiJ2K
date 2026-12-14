@file:Suppress("MissingUseCall") // Responses and bodies are owned by the subscriber or the caller.

package eu.kanade.tachiyomi.network

import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import kotlinx.serialization.serializer
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody
import okio.Buffer
import okio.BufferedSource
import okio.ForwardingSource
import okio.buffer
import rx.Observable
import rx.Producer
import rx.Subscription
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resumeWithException

val jsonMime = "application/json; charset=utf-8".toMediaType()

@Deprecated("Use suspend APIs instead", replaceWith = ReplaceWith("await()"))
fun Call.asObservable(): Observable<Response> =
    Observable.unsafeCreate { subscriber ->
        // Call is one-shot, so each subscriber gets its own clone.
        val call = clone()
        val requestArbiter =
            object : AtomicBoolean(), Producer, Subscription {
                override fun request(n: Long) {
                    if (n == 0L || !compareAndSet(false, true)) return

                    try {
                        val response = call.execute()

                        if (!subscriber.isUnsubscribed) {
                            subscriber.onNext(response)
                            subscriber.onCompleted()
                        }
                    } catch (e: IOException) {
                        if (!subscriber.isUnsubscribed) {
                            subscriber.onError(e)
                        }
                    }
                }

                override fun unsubscribe() {
                    call.cancel()
                }

                override fun isUnsubscribed(): Boolean = call.isCanceled()
            }

        subscriber.add(requestArbiter)
        subscriber.setProducer(requestArbiter)
    }

@Suppress("DEPRECATION")
@Deprecated("Use suspend APIs instead", replaceWith = ReplaceWith("awaitSuccess()"))
fun Call.asObservableSuccess(): Observable<Response> =
    asObservable().doOnNext { response ->
        if (!response.isSuccessful) {
            response.close()

            throw HttpException(response.code)
        }
    }

// Based on https://github.com/gildor/kotlin-coroutines-okhttp
private suspend fun Call.await(callStack: Array<StackTraceElement>): Response =
    suspendCancellableCoroutine { continuation ->
        val callback =
            object : Callback {
                override fun onResponse(
                    call: Call,
                    response: Response,
                ) {
                    continuation.resume(response) { _, value, _ ->
                        value.close()
                    }
                }

                override fun onFailure(
                    call: Call,
                    e: IOException,
                ) {
                    if (continuation.isCancelled) return
                    val exception = IOException(e.message, e).apply { stackTrace = callStack }

                    continuation.resumeWithException(exception)
                }
            }

        enqueue(callback)

        continuation.invokeOnCancellation { cancel() }
    }

suspend fun Call.await(): Response {
    val callStack = Exception("Call stack").stackTrace.run { copyOfRange(fromIndex = 1, toIndex = size) }

    return await(callStack)
}

suspend fun Call.awaitSuccess(): Response {
    val callStack = Exception("Call stack").stackTrace.run { copyOfRange(fromIndex = 1, toIndex = size) }
    val response = await(callStack)

    if (!response.isSuccessful) {
        response.close()

        throw HttpException(response.code).apply { stackTrace = callStack }
    }

    return response
}

fun OkHttpClient.newCachelessCallWithProgress(
    request: Request,
    listener: ProgressListener,
): Call {
    val builder = newBuilder().cache(null)

    builder.addNetworkInterceptor { chain ->
        val originalResponse = chain.proceed(chain.request())
        val body = originalResponse.body
        val progressBody =
            object : ResponseBody() {
                private val buffered: BufferedSource by lazy {
                    object : ForwardingSource(body.source()) {
                        private var totalBytesRead = 0L

                        override fun read(
                            sink: Buffer,
                            byteCount: Long,
                        ): Long {
                            val bytesRead = super.read(sink, byteCount)

                            totalBytesRead += if (bytesRead != -1L) bytesRead else 0
                            listener
                                .update(
                                    bytesRead = totalBytesRead,
                                    contentLength = body.contentLength(),
                                    done = bytesRead == -1L,
                                )

                            return bytesRead
                        }
                    }.buffer()
                }

                override fun contentType() = body.contentType()

                override fun contentLength(): Long = body.contentLength()

                override fun source(): BufferedSource = buffered
            }

        originalResponse
            .newBuilder()
            .body(progressBody)
            .build()
    }

    return builder.build().newCall(request)
}

context(json: Json)
inline fun <reified T> Response.parseAs(): T = decodeFromJsonResponse(serializer(), this)

// Streaming decode avoids buffering the whole response; json-okio is not a dependency.
@OptIn(ExperimentalSerializationApi::class)
context(json: Json)
fun <T> decodeFromJsonResponse(
    deserializer: DeserializationStrategy<T>,
    response: Response,
): T =
    response.body.byteStream().use { stream ->
        json.decodeFromStream(deserializer, stream)
    }
