@file:Suppress("MissingUseCall") // MockWebServer owns the dispatcher and the response buffers.

package eu.kanade.tachiyomi.extension

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.SocketEffect
import okhttp3.OkHttpClient
import okio.Buffer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.util.concurrent.TimeUnit

class InstallerDownloaderTest {
    @TempDir
    lateinit var root: File

    private val server = MockWebServer()
    private val directory get() = File(root, "downloads")
    private val pool = realThreadDispatcher()
    private val dispatcher: CoroutineDispatcher = pool

    @BeforeEach
    fun setUp() {
        server.start()
    }

    @AfterEach
    fun tearDown() {
        server.close()
        pool.close()
    }

    private fun downloader(maxBytes: Long = 1024 * 1024) =
        InstallerDownloader(
            client = { OkHttpClient() },
            directory = directory,
            ioDispatcher = dispatcher,
            maxBytes = maxBytes,
        )

    private fun url() = server.url("/apk/test.apk").toString()

    private fun leftovers(): List<String> = directory.list().orEmpty().toList()

    private fun body(size: Int) = Buffer().write(ByteArray(size) { it.toByte() })

    private fun failure(event: InstallerDownloadEvent): InstallFailure =
        assertInstanceOf(InstallerDownloadEvent.Failed::class.java, event).reason

    @Test
    fun `downloads the APK to a file named after the package`() =
        runTest {
            server.enqueue(MockResponse.Builder().body(body(200_000)).build())

            val events = downloader().download(pkgName = TEST_PACKAGE, url = url()).toList()

            val done = assertInstanceOf(InstallerDownloadEvent.Done::class.java, events.last())

            assertEquals(File(directory, "$TEST_PACKAGE.apk"), done.file)
            assertArrayEquals(ByteArray(200_000) { it.toByte() }, done.file.readBytes())
            assertEquals(listOf("$TEST_PACKAGE.apk"), leftovers())
        }

    @Test
    fun `reports progress with the announced length`() =
        runTest {
            server.enqueue(MockResponse.Builder().body(body(300_000)).build())

            val events = downloader().download(pkgName = TEST_PACKAGE, url = url()).toList()

            val progress = events.filterIsInstance<InstallerDownloadEvent.Progress>()

            assertTrue(progress.all { it.totalBytes == 300_000L })
        }

    @Test
    fun `rejects a package name that would leave the directory`() =
        runTest {
            val names = listOf("../evil", "a/b.c", "..", "a..b", "/etc/passwd", "a.b/../../c.d", "", "x")

            for (name in names) {
                val event = downloader().download(pkgName = name, url = url()).last()

                assertEquals(InstallFailure.InvalidPackageName, failure(event), name)
            }

            assertEquals(0, server.requestCount)
            assertTrue(root.walkTopDown().none { it.isFile })
        }

    @Test
    fun `rejects an announced length above the limit without writing a file`() =
        runTest {
            server.enqueue(MockResponse.Builder().body(body(5_000)).build())

            val event = downloader(maxBytes = 1_000).download(pkgName = TEST_PACKAGE, url = url()).last()

            assertEquals(InstallFailure.TooLarge(1_000), failure(event))
            assertEquals(emptyList<String>(), leftovers())
        }

    @Test
    fun `stops a chunked body that grows past the limit and removes the partial file`() =
        runTest {
            server.enqueue(MockResponse.Builder().chunkedBody(body(500_000), 4_096).build())

            val event = downloader(maxBytes = 100_000).download(pkgName = TEST_PACKAGE, url = url()).last()

            assertEquals(InstallFailure.TooLarge(100_000), failure(event))
            assertEquals(emptyList<String>(), leftovers())
        }

    @Test
    fun `keeps a body exactly at the limit`() =
        runTest {
            server.enqueue(MockResponse.Builder().body(body(1_000)).build())

            val event = downloader(maxBytes = 1_000).download(pkgName = TEST_PACKAGE, url = url()).last()

            assertInstanceOf(InstallerDownloadEvent.Done::class.java, event)
        }

    @Test
    fun `fails on an HTTP error and leaves no file`() =
        runTest {
            server.enqueue(MockResponse.Builder().code(404).build())

            val event = downloader().download(pkgName = TEST_PACKAGE, url = url()).last()

            assertInstanceOf(InstallFailure.DownloadFailed::class.java, failure(event))
            assertEquals(emptyList<String>(), leftovers())
        }

    @Test
    fun `fails on a malformed URL`() =
        runTest {
            val event = downloader().download(pkgName = TEST_PACKAGE, url = "not a url").last()

            assertInstanceOf(InstallFailure.DownloadFailed::class.java, failure(event))
        }

    @Test
    fun `removes the partial file when the connection drops mid-body`() =
        runTest {
            server
                .enqueue(
                    MockResponse
                        .Builder()
                        .body(body(100_000))
                        .onResponseBody(SocketEffect.CloseSocket())
                        .build(),
                )

            val event = downloader().download(pkgName = TEST_PACKAGE, url = url()).last()

            assertInstanceOf(InstallFailure.DownloadFailed::class.java, failure(event))
            assertEquals(emptyList<String>(), leftovers())
        }

    @Test
    fun `cancelling the collector stops a slow download and removes the partial file`() =
        runTest {
            server.enqueue(
                MockResponse
                    .Builder()
                    .body(body(500_000))
                    .throttleBody(bytesPerPeriod = 10_000, period = 1, unit = TimeUnit.SECONDS)
                    .build(),
            )

            val job = launch(dispatcher) { downloader().download(pkgName = TEST_PACKAGE, url = url()).collect { } }

            // The real dispatcher gives real delays: the test dispatcher would skip them.
            withContext(dispatcher) {
                withTimeout(WAIT_MILLIS) {
                    while (directory.listFiles().orEmpty().none { it.length() > 0 }) delay(POLL_MILLIS)
                }

                withTimeout(WAIT_MILLIS) { job.cancelAndJoin() }
            }

            assertTrue(job.isCancelled)
            assertEquals(emptyList<String>(), leftovers())
        }

    private companion object {
        const val WAIT_MILLIS = 10_000L
        const val POLL_MILLIS = 20L
    }
}
