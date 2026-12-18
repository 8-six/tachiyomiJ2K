package eu.kanade.tachiyomi.data.updater

import eu.kanade.tachiyomi.ui.updater.FakeLongPreference
import eu.kanade.tachiyomi.ui.updater.appUpdateCheck
import eu.kanade.tachiyomi.ui.updater.newUpdate
import eu.kanade.tachiyomi.updater.AppUpdateChannel
import eu.kanade.tachiyomi.updater.AppUpdateResult
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.io.File
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

class AppUpdateCheckTest {
    private val update = newUpdate()
    private val channels = mutableListOf<AppUpdateChannel>()

    @Test
    fun `an automatic check waits until last_app_check is a day old`() =
        runTest {
            val lastCheck = FakeLongPreference(initial = DAY_ZERO)
            val early = check(lastCheck = lastCheck, now = DAY_ZERO + 23.hours.inWholeMilliseconds)

            assertEquals(AppUpdateResult.NoNewUpdate, early.run(isUserPrompt = false))
            assertEquals(emptyList<AppUpdateChannel>(), channels)

            val due = check(lastCheck = lastCheck, now = DAY_ZERO + 1.days.inWholeMilliseconds)

            assertEquals(update, due.run(isUserPrompt = false))
            assertEquals(DAY_ZERO + 1.days.inWholeMilliseconds, lastCheck.get())
            assertEquals(update, due.available.value)
        }

    @Test
    fun `nightlies are due after an hour`() =
        runTest {
            val check =
                check(
                    lastCheck = FakeLongPreference(initial = DAY_ZERO),
                    now = DAY_ZERO + 1.hours.inWholeMilliseconds,
                    channel = AppUpdateChannel.NIGHTLY,
                )

            check.run(isUserPrompt = false)

            assertEquals(listOf(AppUpdateChannel.NIGHTLY), channels)
        }

    @Test
    fun `a check the user asks for always runs`() =
        runTest {
            val check = check(lastCheck = FakeLongPreference(initial = DAY_ZERO), now = DAY_ZERO)

            assertEquals(update, check.run(isUserPrompt = true))
            assertEquals(listOf(AppUpdateChannel.STABLE), channels)
        }

    @Test
    fun `a skipped update comes back only when the user checks`() =
        runTest {
            val check = check(now = 2.days.inWholeMilliseconds)

            check.run(isUserPrompt = true)
            check.onDownload(AppDownloadState.Ready(File("update.apk")))
            check.skip()

            assertNull(check.available.value)
            assertEquals(AppDownloadState.Idle, check.download.value)

            check.run(isUserPrompt = false)
            assertNull(check.available.value)

            check.run(isUserPrompt = true)
            assertEquals(update, check.available.value)
        }

    private fun check(
        lastCheck: FakeLongPreference = FakeLongPreference(),
        now: Long,
        channel: AppUpdateChannel = AppUpdateChannel.STABLE,
    ) = appUpdateCheck(
        source = { asked ->
            channels += asked
            update
        },
        lastCheck = lastCheck,
        channel = channel,
        now = now,
    )

    private companion object {
        val DAY_ZERO = 10.days.inWholeMilliseconds
    }
}
