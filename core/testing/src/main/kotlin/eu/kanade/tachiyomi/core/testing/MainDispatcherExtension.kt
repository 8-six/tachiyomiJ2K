package eu.kanade.tachiyomi.core.testing

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.extension.AfterEachCallback
import org.junit.jupiter.api.extension.BeforeEachCallback
import org.junit.jupiter.api.extension.ExtensionContext

/** Replaces Dispatchers.Main with [testDispatcher] for one test. Pass it to runTest to share the scheduler. */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherExtension(
    val testDispatcher: TestDispatcher = StandardTestDispatcher(),
) : BeforeEachCallback,
    AfterEachCallback {
    val scheduler: TestCoroutineScheduler
        get() = testDispatcher.scheduler

    override fun beforeEach(context: ExtensionContext) {
        start()
    }

    override fun afterEach(context: ExtensionContext) {
        stop()
    }

    fun start() {
        Dispatchers.setMain(testDispatcher)
    }

    fun stop() {
        Dispatchers.resetMain()
    }
}
