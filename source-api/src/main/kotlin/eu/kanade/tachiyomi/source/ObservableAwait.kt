package eu.kanade.tachiyomi.source

import kotlinx.coroutines.suspendCancellableCoroutine
import rx.Observable
import rx.Subscriber
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal suspend fun <T> Observable<T>.awaitSingle(): T = single().awaitOne()

private suspend fun <T> Observable<T>.awaitOne(): T =
    suspendCancellableCoroutine { continuation ->
        val subscription =
            subscribe(
                object : Subscriber<T>() {
                    override fun onStart() {
                        request(1)
                    }

                    override fun onNext(value: T) {
                        if (continuation.isActive) {
                            continuation.resume(value)
                        }
                    }

                    override fun onCompleted() {
                        if (continuation.isActive) {
                            continuation.resumeWithException(IllegalStateException("Observable emitted no value"))
                        }
                    }

                    override fun onError(e: Throwable) {
                        if (continuation.isActive) {
                            continuation.resumeWithException(e)
                        }
                    }
                },
            )

        continuation.invokeOnCancellation { subscription.unsubscribe() }
    }
