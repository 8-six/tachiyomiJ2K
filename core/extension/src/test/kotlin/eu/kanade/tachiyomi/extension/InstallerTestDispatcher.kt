@file:Suppress("MissingUseCall") // The test class closes the dispatcher in its teardown.

package eu.kanade.tachiyomi.extension

import kotlinx.coroutines.ExecutorCoroutineDispatcher
import kotlinx.coroutines.asCoroutineDispatcher
import java.util.concurrent.Executors

// Blocking reads need real threads. A test dispatcher would run them on the test thread and stall it.
internal fun realThreadDispatcher(): ExecutorCoroutineDispatcher =
    Executors.newCachedThreadPool().asCoroutineDispatcher()
