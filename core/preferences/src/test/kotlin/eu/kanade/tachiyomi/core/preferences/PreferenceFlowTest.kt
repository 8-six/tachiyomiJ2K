package eu.kanade.tachiyomi.core.preferences

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PreferenceFlowTest {
    @Test
    fun `changes emits the current value updates on writes and cleans up the listener on cancel`() =
        runTest {
            val fake = FakeSharedPreferences()
            val preference = AndroidPreferenceStore(fake).getInt("counter", 0)
            val values = mutableListOf<Int>()
            val job = launch(UnconfinedTestDispatcher(testScheduler)) { preference.changes().collect { values += it } }

            assertEquals(listOf(0), values)
            assertEquals(1, fake.listenerCount)

            preference.set(1)
            assertEquals(listOf(0, 1), values)

            preference.set(1)
            assertEquals(listOf(0, 1), values)

            preference.set(2)
            assertEquals(listOf(0, 1, 2), values)

            job.cancelAndJoin()

            assertTrue(job.isCancelled)
            assertEquals(0, fake.listenerCount)
        }

    @Test
    fun `each collector receives updates and cancelling one keeps the other subscribed`() =
        runTest {
            val fake = FakeSharedPreferences()
            val preference = AndroidPreferenceStore(fake).getInt("counter", 0)
            val firstValues = mutableListOf<Int>()
            val secondValues = mutableListOf<Int>()
            val firstJob =
                launch(UnconfinedTestDispatcher(testScheduler)) { preference.changes().collect { firstValues += it } }

            val secondJob =
                launch(UnconfinedTestDispatcher(testScheduler)) { preference.changes().collect { secondValues += it } }

            assertEquals(2, fake.listenerCount)

            preference.set(1)
            assertEquals(listOf(0, 1), firstValues)
            assertEquals(listOf(0, 1), secondValues)

            firstJob.cancelAndJoin()
            assertEquals(1, fake.listenerCount)

            preference.set(2)
            assertEquals(listOf(0, 1), firstValues)
            assertEquals(listOf(0, 1, 2), secondValues)

            secondJob.cancelAndJoin()
            assertEquals(0, fake.listenerCount)
        }

    @Test
    fun `first cancels the listener after emitting the current value`() =
        runTest {
            val fake = FakeSharedPreferences()
            val preference = AndroidPreferenceStore(fake).getString(key = "name", defaultValue = "initial")

            val value = preference.changes().first()

            assertEquals("initial", value)
            assertEquals(0, fake.listenerCount)
        }

    @Test
    fun `clear emits the default value`() =
        runTest {
            val fake = FakeSharedPreferences()
            val store = AndroidPreferenceStore(fake)
            val preference = store.getInt("counter", 0)

            preference.set(4)
            val values = mutableListOf<Int>()
            val job = launch(UnconfinedTestDispatcher(testScheduler)) { preference.changes().collect { values += it } }

            assertEquals(listOf(4), values)

            store.clear()

            assertEquals(listOf(4, 0), values)
            job.cancelAndJoin()
        }

    @Test
    fun `enum changes fall back to the default for an invalid stored name`() =
        runTest {
            val fake = FakeSharedPreferences()
            val store = AndroidPreferenceStore(fake)
            val preference = store.getEnum("flash_color", FlashColor.BLACK)

            preference.set(FlashColor.WHITE)
            val values = mutableListOf<FlashColor>()
            val job = launch(UnconfinedTestDispatcher(testScheduler)) { preference.changes().collect { values += it } }

            assertEquals(listOf(FlashColor.WHITE), values)

            store.getString(key = "flash_color").set("NOT_A_COLOR")

            assertEquals(listOf(FlashColor.WHITE, FlashColor.BLACK), values)
            assertEquals(FlashColor.BLACK, preference.get())
            job.cancelAndJoin()
        }

    @Test
    fun `changes reflects writes from another preference on the same key`() =
        runTest {
            val fake = FakeSharedPreferences()
            val first = AndroidPreferenceStore(fake).getBoolean("flag", false)
            val second = AndroidPreferenceStore(fake).getBoolean("flag", false)
            val values = mutableListOf<Boolean>()
            val job = launch(UnconfinedTestDispatcher(testScheduler)) { first.changes().collect { values += it } }

            second.set(true)

            assertEquals(listOf(false, true), values)
            job.cancelAndJoin()
        }
}
