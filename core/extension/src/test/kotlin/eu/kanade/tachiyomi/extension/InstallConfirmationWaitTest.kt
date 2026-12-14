package eu.kanade.tachiyomi.extension

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalCoroutinesApi::class)
class InstallConfirmationWaitTest {
    @Test
    fun `returns a success that finishes before the timeout`() =
        runTest {
            val failure = awaitConfirmationOrTimeout(5.minutes) { null }

            assertNull(failure)
        }

    @Test
    fun `returns the install failure that finishes before the timeout`() =
        runTest {
            val failure =
                awaitConfirmationOrTimeout(5.minutes) {
                    delay(1.minutes)

                    InstallFailure.NotSigned
                }

            assertEquals(InstallFailure.NotSigned, failure)
        }

    @Test
    fun `returns a confirmation timeout after the configured time`() =
        runTest {
            val outcome = async { awaitConfirmationOrTimeout(5.minutes) { awaitCancellation() } }

            runCurrent()
            advanceTimeBy(5.minutes.inWholeMilliseconds - 1)
            runCurrent()

            assertFalse(outcome.isCompleted)

            advanceTimeBy(1)
            runCurrent()

            assertEquals(InstallFailure.ConfirmationTimeout, outcome.await())
        }

    @Test
    fun `cancelling the caller cancels the wait instead of timing out`() =
        runTest {
            val results = mutableListOf<InstallFailure?>()
            val job =
                launch {
                    results += awaitConfirmationOrTimeout(5.minutes) { awaitCancellation() }
                }

            runCurrent()
            job.cancel()
            job.join()

            assertTrue(results.isEmpty())
        }
}
