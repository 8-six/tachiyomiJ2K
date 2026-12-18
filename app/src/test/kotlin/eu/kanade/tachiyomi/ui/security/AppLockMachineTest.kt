package eu.kanade.tachiyomi.ui.security

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AppLockMachineTest {
    private var now = 1_000_000L
    private val machine = AppLockMachine(clock = { now })

    @Test
    fun `a cold start with the lock on asks for an unlock and covers the app`() {
        assertTrue(machine.onForeground(settings(lockAfter = 0)))
        assertTrue(machine.lockedState.value)
    }

    @Test
    fun `the lock off never covers the app`() {
        assertFalse(machine.onForeground(settings(isEnabled = false)))
        assertFalse(machine.lockedState.value)
    }

    @Test
    fun `an unlock uncovers the app and returns the time to store as last unlock`() {
        machine.onForeground(settings())
        machine.onPromptShown()

        assertEquals(now, machine.onUnlocked())
        assertFalse(machine.lockedState.value)
        assertFalse(machine.onForeground(settings()))
    }

    @Test
    fun `always relocks on every return from the background`() {
        unlock()

        assertEquals(now, machine.onBackground(settings(lockAfter = 0)))
        now += 1_000

        assertTrue(machine.onForeground(settings(lockAfter = 0, lastUnlock = now - 1_000)))
    }

    @Test
    fun `lock after five minutes waits five minutes in the background`() {
        unlock()

        val left = checkNotNull(machine.onBackground(settings(lockAfter = 5)))

        now += 4 * MINUTE
        assertFalse(machine.onForeground(settings(lockAfter = 5, lastUnlock = left)))
        assertFalse(machine.lockedState.value)

        machine.onBackground(settings(lockAfter = 5, lastUnlock = left))
        now += 5 * MINUTE
        assertTrue(machine.onForeground(settings(lockAfter = 5, lastUnlock = now - 5 * MINUTE)))
    }

    @Test
    fun `the idle time counts from when the user left, not from the unlock`() {
        unlock()
        now += 30 * MINUTE

        val left = checkNotNull(machine.onBackground(settings(lockAfter = 5, lastUnlock = now - 30 * MINUTE)))

        now += MINUTE

        assertFalse(machine.onForeground(settings(lockAfter = 5, lastUnlock = left)))
    }

    @Test
    fun `never keeps the app open until the process dies`() {
        unlock()
        machine.onBackground(settings(lockAfter = -1))
        now += 600 * MINUTE

        assertFalse(machine.onForeground(settings(lockAfter = -1)))
    }

    @Test
    fun `the prompt sending the app to the background does not relock or prompt twice`() {
        assertTrue(machine.onForeground(settings()))
        machine.onPromptShown()

        assertNull(machine.onBackground(settings()))
        assertFalse(machine.onForeground(settings()))
        assertTrue(machine.lockedState.value)
    }

    @Test
    fun `a failed prompt keeps the app covered until an unlock`() {
        machine.onForeground(settings())
        machine.onPromptShown()
        machine.onPromptFailed()

        assertTrue(machine.lockedState.value)
        assertTrue(machine.onForeground(settings()))
    }

    @Test
    fun `release uncovers the app when nothing can unlock it`() {
        machine.onForeground(settings())
        machine.release()

        assertFalse(machine.lockedState.value)
    }

    private fun unlock() {
        machine.onForeground(settings())
        machine.onPromptShown()
        machine.onUnlocked()
    }

    private fun settings(
        isEnabled: Boolean = true,
        lockAfter: Int = 0,
        lastUnlock: Long = 0L,
    ) = AppLockSettings(isEnabled = isEnabled, lockAfterMinutes = lockAfter, lastUnlockMillis = lastUnlock)

    private companion object {
        const val MINUTE = 60_000L
    }
}
