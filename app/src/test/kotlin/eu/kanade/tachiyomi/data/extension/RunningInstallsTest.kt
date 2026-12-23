package eu.kanade.tachiyomi.data.extension

import eu.kanade.tachiyomi.feature.extensions.state.InstallStep
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RunningInstallsTest {
    @Test
    fun `an install goes on when its follower leaves and a second one follows it from the start`() =
        runTest {
            val installs = RunningInstalls(backgroundScope)
            val release = MutableSharedFlow<Unit>()
            var starts = 0
            val install = {
                flow {
                    starts += 1
                    emit(InstallStep.DOWNLOADING)
                    release.first()
                    emit(InstallStep.INSTALLED)
                }
            }

            val first = launch { installs.follow("a", install).collect {} }

            runCurrent()
            first.cancel()
            runCurrent()
            assertEquals(setOf("a"), installs.ids)

            val seen = mutableListOf<InstallStep>()
            val second = launch { installs.follow("a", install).toList(seen) }

            runCurrent()
            release.emit(Unit)
            runCurrent()

            assertEquals(listOf(InstallStep.DOWNLOADING, InstallStep.INSTALLED), seen)
            assertTrue(second.isCompleted)
            assertEquals(1, starts)
            assertTrue(installs.ids.isEmpty())
        }

    @Test
    fun `cancel stops the install and ends its followers`() =
        runTest {
            val installs = RunningInstalls(backgroundScope)
            var isStopped = false
            val install = {
                flow {
                    try {
                        emit(InstallStep.DOWNLOADING)
                        awaitCancellation()
                    } finally {
                        isStopped = true
                    }
                }
            }

            val follower = launch { installs.follow("a", install).collect {} }

            runCurrent()
            installs.cancel("a")
            runCurrent()

            assertTrue(isStopped)
            assertTrue(follower.isCompleted)
            assertTrue(installs.ids.isEmpty())
        }

    @Test
    fun `installing again right after a cancel starts over`() =
        runTest {
            val installs = RunningInstalls(backgroundScope)
            var starts = 0
            val install = {
                flow {
                    starts += 1
                    emit(InstallStep.DOWNLOADING)
                    awaitCancellation()
                }
            }

            val first = launch { installs.follow("a", install).collect {} }

            runCurrent()
            installs.cancel("a")

            val second = launch { installs.follow("a", install).collect {} }

            runCurrent()

            assertTrue(first.isCompleted)
            assertTrue(second.isActive)
            assertEquals(2, starts)
            assertEquals(setOf("a"), installs.ids)
            second.cancel()
        }
}
