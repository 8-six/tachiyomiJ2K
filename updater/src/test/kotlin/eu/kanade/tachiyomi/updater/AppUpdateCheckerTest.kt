package eu.kanade.tachiyomi.updater

import eu.kanade.tachiyomi.updater.UpdaterFixtures.json
import eu.kanade.tachiyomi.updater.UpdaterFixtures.status
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.io.IOException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class AppUpdateCheckerTest {
    private val server = MockWebServer()

    private val checker by lazy {
        AppUpdateChecker(OkHttpClient(), apiUrl = server.url("/").toString().trimEnd('/'))
    }

    private val installed = InstalledApp(versionName = "1.2.0", abis = listOf("arm64-v8a"))

    @BeforeEach
    fun setUp() {
        server.start()
    }

    @AfterEach
    fun tearDown() {
        server.close()
    }

    @Test
    fun `stable reads the latest release of the fork and picks the device's file`() =
        runTest {
            server.enqueue(json("latest_release.json"))

            val result = checker.check(installed, AppUpdateChannel.STABLE)

            assertEquals("/repos/8-six/tachiyomiJ2K/releases/latest", server.takeRequest().url.encodedPath)
            val update = result as AppUpdateResult.NewUpdate

            assertEquals("v1.3.0", update.release.version)
            assertEquals("### Added\n- Something new", update.release.info)
            assertTrue(update.apkUrl.endsWith("/tachi-v1.3.0-arm64-v8a.apk"))
            assertTrue(checkNotNull(update.checksumsUrl).endsWith("/SHA256SUMS"))
        }

    @Test
    fun `stable finds nothing when the installed build is as new`() =
        runTest {
            server.enqueue(json("latest_release.json"))

            val result = checker.check(installed.copy(versionName = "1.3.0"), AppUpdateChannel.STABLE)

            assertEquals(AppUpdateResult.NoNewUpdate, result)
        }

    @Test
    fun `a repository without releases has no update`() =
        runTest {
            server.enqueue(status(404))

            assertEquals(AppUpdateResult.NoNewUpdate, checker.check(installed, AppUpdateChannel.STABLE))
        }

    @Test
    fun `a GitHub error is an IOException`() =
        runTest {
            server.enqueue(status(503))

            assertThrows<IOException> { checker.check(installed, AppUpdateChannel.STABLE) }
        }

    @Test
    fun `GitHub's rate limit is told apart`() =
        runTest {
            server.enqueue(status(403))

            assertThrows<AppUpdateRateLimitedException> { checker.check(installed, AppUpdateChannel.STABLE) }
        }

    @Test
    fun `an answer that is not GitHub's is an IOException`() =
        runTest {
            server.enqueue(MockResponse(code = 200, body = "<html>sign in to this network</html>"))

            assertThrows<IOException> { checker.check(installed, AppUpdateChannel.STABLE) }
        }

    @Test
    fun `beta picks the newest version among the releases and skips the nightly`() =
        runTest {
            server.enqueue(json("releases.json"))

            val result = checker.check(installed, AppUpdateChannel.BETA)

            assertEquals("/repos/8-six/tachiyomiJ2K/releases", server.takeRequest().url.encodedPath)
            val update = result as AppUpdateResult.NewUpdate

            assertEquals("v1.4.0-b2", update.release.version)
            assertTrue(update.apkUrl.endsWith("/tachi-v1.4.0-b2-universal.apk"))
        }

    @Test
    fun `nightly lists the commits since the installed build as notes`() =
        runTest {
            server.enqueue(json("nightly_release.json"))
            server.enqueue(json("compare.json"))
            val nightlyBuild = installed.copy(commitSha = "0000000", buildTime = "2026-12-14T00:00Z")

            val result = checker.check(nightlyBuild, AppUpdateChannel.NIGHTLY)

            assertEquals("/repos/8-six/tachiyomiJ2K/releases/tags/tachi-nightly", server.takeRequest().url.encodedPath)
            assertEquals("/repos/8-six/tachiyomiJ2K/compare/0000000...abc1234", server.takeRequest().url.encodedPath)
            val update = result as AppUpdateResult.NewUpdate

            assertTrue(update.release.info.startsWith("### Changes since your build (3)"))
            assertTrue(update.apkUrl.endsWith("/tachi-nightly-20261215-abc1234-arm64-v8a.apk"))
        }

    @Test
    fun `nightly keeps the release notes when the comparison fails`() =
        runTest {
            server.enqueue(json("nightly_release.json"))
            server.enqueue(status(500))
            val nightlyBuild = installed.copy(commitSha = "0000000", buildTime = "2026-12-14T00:00Z")

            val update = checker.check(nightlyBuild, AppUpdateChannel.NIGHTLY) as AppUpdateResult.NewUpdate

            assertEquals("Nightly build of next at abc1234.", update.release.info)
        }

    @Test
    fun `nightly of the installed commit is no update`() =
        runTest {
            server.enqueue(json("nightly_release.json"))

            val result = checker.check(installed.copy(commitSha = "abc1234"), AppUpdateChannel.NIGHTLY)

            assertEquals(AppUpdateResult.NoNewUpdate, result)
        }

    @Test
    fun `automatic checks wait an hour for nightlies and a day otherwise`() {
        assertFalse(isDueAfter(AppUpdateChannel.NIGHTLY, 59.minutes))
        assertTrue(isDueAfter(AppUpdateChannel.NIGHTLY, 1.hours))
        assertFalse(isDueAfter(AppUpdateChannel.STABLE, 1.hours))
        assertTrue(isDueAfter(AppUpdateChannel.BETA, 24.hours))
    }

    @Test
    fun `a last check in the future, from a clock that was wrong, does not hold the next one`() {
        assertTrue(isDueAfter(AppUpdateChannel.NIGHTLY, -1.hours))
    }

    private fun isDueAfter(
        channel: AppUpdateChannel,
        elapsed: Duration,
    ): Boolean {
        val last = 1_000_000_000L

        return AppUpdateChecker.isDue(
            channel = channel,
            lastCheckMillis = last,
            nowMillis = last + elapsed.inWholeMilliseconds,
        )
    }
}
