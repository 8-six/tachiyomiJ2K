package eu.kanade.tachiyomi.updater

import eu.kanade.tachiyomi.updater.UpdaterFixtures.bytes
import eu.kanade.tachiyomi.updater.UpdaterFixtures.status
import eu.kanade.tachiyomi.updater.UpdaterFixtures.text
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.io.IOException
import java.security.MessageDigest

class AppUpdateDownloaderTest {
    private val server = MockWebServer()

    private val downloader = AppUpdateDownloader(OkHttpClient())

    // Not an APK: the downloader only moves bytes and checks their hash.
    private val apk = ByteArray(200_000) { index -> (index % 251).toByte() }

    @TempDir
    lateinit var dir: File

    private val target by lazy { File(dir, "update.apk") }

    @BeforeEach
    fun setUp() {
        server.start()
    }

    @AfterEach
    fun tearDown() {
        server.close()
    }

    @Test
    fun `downloads the file, verifies it and reports progress up to 100`() =
        runTest {
            server.enqueue(text("${sha256(apk)}  ./$APK_NAME\n${"0".repeat(64)}  ./other.apk\n"))
            server.enqueue(bytes(apk))
            val progress = mutableListOf<Int>()

            val file = downloader.download(update(checksums = true), target) { percent -> progress += percent }

            assertArrayEquals(apk, file.readBytes())
            assertEquals(100, progress.last())
            assertEquals(progress.sorted().distinct(), progress)
            assertFalse(File(dir, "update.apk.part").exists())
        }

    @Test
    fun `a file that doesn't match its checksum is thrown away`() =
        runTest {
            server.enqueue(text("${"0".repeat(64)}  ./$APK_NAME\n"))
            server.enqueue(bytes(apk))

            assertThrows<AppUpdateVerificationException> { downloader.download(update(checksums = true), target) }
            assertFalse(target.exists())
            assertFalse(File(dir, "update.apk.part").exists())
        }

    @Test
    fun `a file missing from the checksums isn't downloaded`() =
        runTest {
            server.enqueue(text("${sha256(apk)}  ./other.apk\n"))

            assertThrows<AppUpdateVerificationException> { downloader.download(update(checksums = true), target) }
            assertEquals(1, server.requestCount)
        }

    @Test
    fun `a release without checksums is downloaded as is`() =
        runTest {
            server.enqueue(bytes(apk))

            val file = downloader.download(update(checksums = false), target)

            assertArrayEquals(apk, file.readBytes())
        }

    @Test
    fun `a failed download is an IOException and leaves nothing behind`() =
        runTest {
            server.enqueue(status(404))

            assertThrows<IOException> { downloader.download(update(checksums = false), target) }
            assertFalse(target.exists())
        }

    @Test
    fun `the profile is downloaded and verified as the file is`() =
        runTest {
            server.enqueue(text("${sha256(apk)}  ./$PROFILE_NAME\n"))
            server.enqueue(bytes(apk))

            assertTrue(downloader.downloadProfile(update(checksums = true, profile = true), target))
            assertArrayEquals(apk, target.readBytes())
        }

    @Test
    fun `an update goes on without a profile that can't be had, and none stays from the last one`() =
        runTest {
            target.writeText("old")
            assertFalse(downloader.downloadProfile(update(checksums = true), target))
            assertFalse(target.exists())

            target.writeText("old")
            server.enqueue(status(404))
            assertFalse(downloader.downloadProfile(update(checksums = false, profile = true), target))
            assertFalse(target.exists())

            server.enqueue(text("${"0".repeat(64)}  ./$PROFILE_NAME\n"))
            server.enqueue(bytes(apk))
            assertFalse(downloader.downloadProfile(update(checksums = true, profile = true), target))
            assertFalse(target.exists())
        }

    private fun update(
        checksums: Boolean,
        profile: Boolean = false,
    ) = AppUpdateResult.NewUpdate(
        release = UpdaterFixtures.release("latest_release.json"),
        apkUrl = server.url("/download/$APK_NAME").toString(),
        checksumsUrl = if (checksums) server.url("/download/SHA256SUMS").toString() else null,
        profileUrl = if (profile) server.url("/download/$PROFILE_NAME").toString() else null,
    )

    private fun sha256(content: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(content).joinToString("") { byte -> "%02x".format(byte) }

    private companion object {
        const val APK_NAME = "tachi-v1.3.0-arm64-v8a.apk"
        const val PROFILE_NAME = "tachi-v1.3.0.dm"
    }
}
