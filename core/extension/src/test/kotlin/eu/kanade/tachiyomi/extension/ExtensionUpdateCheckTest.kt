package eu.kanade.tachiyomi.extension

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.time.Duration.Companion.hours

class ExtensionUpdateCheckTest {
    private fun installed(
        pkg: String,
        code: Long = 5,
        lib: Double = 1.5,
    ) = LoadedExtension(
        name = pkg,
        pkgName = pkg,
        versionName = "1",
        versionCode = code,
        libVersion = lib,
        lang = "en",
        isNsfw = false,
        sources = emptyList(),
        factoryClass = null,
        isShared = true,
    )

    private fun available(
        pkg: String,
        code: Long = 6,
        lib: Double = 1.5,
    ) = AvailableExtension(
        name = pkg,
        pkgName = pkg,
        versionName = "1",
        versionCode = code,
        libVersion = lib,
        lang = "en",
        isNsfw = false,
        apkName = "x.apk",
        iconUrl = "x.png",
        sources = emptyList(),
        repoUrl = "https://a.example",
    )

    private fun check(
        installed: List<LoadedExtension>,
        available: List<AvailableExtension>,
        untrusted: Set<String> = emptySet(),
        notified: Set<ExtensionUpdateCheckKey> = emptySet(),
    ) = ExtensionUpdateCheck.check(
        installed = installed,
        available = available,
        untrustedPackages = untrusted,
        notified = notified,
    )

    @Test
    fun `a new update is pending and notified once`() {
        val first = check(listOf(installed("a")), listOf(available("a")))

        assertEquals(listOf("a"), first.toNotify.map { it.pkgName })
        assertEquals(setOf(ExtensionUpdateCheckKey("a", 6)), first.notified)

        val second = check(listOf(installed("a")), listOf(available("a")), notified = first.notified)

        assertEquals(1, second.pending.size)
        assertTrue(second.toNotify.isEmpty())
        assertEquals(first.notified, second.notified)
    }

    @Test
    fun `a newer version of a notified package notifies again`() {
        val notified = setOf(ExtensionUpdateCheckKey("a", 6))

        val result = check(listOf(installed("a")), listOf(available("a", code = 7)), notified = notified)

        assertEquals(listOf(7L), result.toNotify.map { it.versionCode })
        assertEquals(setOf(ExtensionUpdateCheckKey("a", 7)), result.notified)
    }

    @Test
    fun `an installed update leaves the notified set`() {
        val notified = setOf(ExtensionUpdateCheckKey("a", 6))

        val result = check(listOf(installed("a", code = 6)), listOf(available("a", code = 6)), notified = notified)

        assertTrue(result.pending.isEmpty())
        assertTrue(result.notified.isEmpty())
    }

    @Test
    fun `an obsolete extension and an untrusted one give no update`() {
        val result =
            check(
                installed = listOf(installed("gone"), installed("a")),
                available = listOf(available("a"), available("b")),
                untrusted = setOf("a"),
            )

        assertTrue(result.pending.isEmpty())
        assertTrue(result.toNotify.isEmpty())
    }

    @Test
    fun `an empty repository list keeps the stored keys`() {
        val notified = setOf(ExtensionUpdateCheckKey("a", 6))

        val result = check(listOf(installed("a")), emptyList(), notified = notified)

        assertTrue(result.pending.isEmpty())
        assertEquals(notified, result.notified)
    }

    @Test
    fun `a newer supported library version is an update`() {
        val result = check(listOf(installed("a", lib = 1.5)), listOf(available("a", code = 5, lib = 1.6)))

        assertEquals(1, result.pending.size)
    }

    @Test
    fun `an offer with a library version the host does not load is no update`() {
        val tooNew = check(listOf(installed("a", lib = 1.5)), listOf(available("a", code = 9, lib = 1.8)))
        val nan = check(listOf(installed("a", lib = 1.5)), listOf(available("a", code = 9, lib = Double.NaN)))

        assertTrue(tooNew.pending.isEmpty())
        assertTrue(nan.pending.isEmpty())
    }

    @Test
    fun `the newest copy among repositories decides`() {
        val result = check(listOf(installed("a")), listOf(available("a", code = 7), available("a", code = 9)))

        assertEquals(listOf(9L), result.pending.map { it.versionCode })
    }

    @Test
    fun `the default schedule is the J2K one`() {
        val schedule = ExtensionUpdateCheckSchedule()

        assertEquals(12.hours, schedule.minInterval)
        assertEquals(1.hours, schedule.flex)
        assertEquals(ExtensionUpdateCheckNetwork.Connected, schedule.network)
    }

    @Test
    fun `a run is never due before the interval has passed`() {
        val schedule = ExtensionUpdateCheckSchedule()
        val interval = schedule.minInterval.inWholeMilliseconds

        val isDue = schedule.isDue(lastRunMillis = LAST_RUN, nowMillis = LAST_RUN + interval - 1)

        assertFalse(isDue)
    }

    @Test
    fun `a run is due at the interval and when there was no earlier run`() {
        val schedule = ExtensionUpdateCheckSchedule()
        val interval = schedule.minInterval.inWholeMilliseconds

        assertTrue(schedule.isDue(lastRunMillis = LAST_RUN, nowMillis = LAST_RUN + interval))
        assertTrue(schedule.isDue(lastRunMillis = null, nowMillis = LAST_RUN))
    }

    @Test
    fun `a clock that moved back makes the run due`() {
        val schedule = ExtensionUpdateCheckSchedule()

        val isDue = schedule.isDue(lastRunMillis = LAST_RUN, nowMillis = LAST_RUN - 1)

        assertTrue(isDue)
    }

    private companion object {
        const val LAST_RUN = 1_000_000L
    }
}
