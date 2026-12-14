package eu.kanade.tachiyomi.extension.update

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import eu.kanade.tachiyomi.extension.ExtensionUpdateCheckKey
import eu.kanade.tachiyomi.extension.ExtensionUpdateSettings
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
class ExtensionUpdateWorkerTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private val failedFetch =
        ExtensionUpdateInput(
            installed = emptyList(),
            available = emptyList(),
            untrustedPackages = emptySet(),
            isFetchFailed = true,
        )

    private val enabledSettings =
        object : ExtensionUpdateSettings {
            override val isUpdateCheckEnabled: Boolean = true
        }

    private fun updateAvailable() =
        ExtensionUpdateInput(
            installed = listOf(installedExtension("a")),
            available = listOf(availableExtension("a")),
            untrustedPackages = emptySet(),
            isFetchFailed = false,
        )

    private fun worker(
        input: ExtensionUpdateInput,
        store: NotifiedUpdatesStore = FakeNotifiedUpdatesStore(),
        attempt: Int = 0,
        settings: ExtensionUpdateSettings = enabledSettings,
    ): ExtensionUpdateWorker {
        val checker = ExtensionUpdateChecker(FakeExtensionUpdateSource(input), store, FakeExtensionUpdateNotifier())
        val factory =
            object : WorkerFactory() {
                override fun createWorker(
                    appContext: Context,
                    workerClassName: String,
                    workerParameters: WorkerParameters,
                ): ListenableWorker =
                    ExtensionUpdateWorker(
                        context = appContext,
                        params = workerParameters,
                        checker = checker,
                        settings = settings,
                    )
            }

        return TestListenableWorkerBuilder<ExtensionUpdateWorker>(context)
            .setWorkerFactory(factory)
            .setRunAttemptCount(attempt)
            .build()
    }

    @Test
    fun `a finished check succeeds`() =
        runTest {
            val input =
                updateAvailable()

            assertEquals(ListenableWorker.Result.success(), worker(input).doWork())
        }

    @Test
    fun `a failed fetch retries`() =
        runTest {
            assertEquals(ListenableWorker.Result.retry(), worker(failedFetch).doWork())
        }

    @Test
    fun `a failed fetch stops retrying after the limit`() =
        runTest {
            val result = worker(failedFetch, attempt = ExtensionUpdateWorker.MAX_RETRIES).doWork()

            assertEquals(ListenableWorker.Result.success(), result)
        }

    @Test
    fun `a store that cannot write fails the run`() =
        runTest {
            val store =
                object : NotifiedUpdatesStore {
                    override suspend fun read() = emptySet<ExtensionUpdateCheckKey>()

                    override suspend fun write(keys: Set<ExtensionUpdateCheckKey>): Unit =
                        throw IOException("disk full")
                }

            val input =
                updateAvailable()

            assertEquals(ListenableWorker.Result.failure(), worker(input, store).doWork())
        }

    @Test
    fun `a disabled update check succeeds without running the check`() =
        runTest {
            val store = FakeNotifiedUpdatesStore()
            val disabled =
                object : ExtensionUpdateSettings {
                    override val isUpdateCheckEnabled: Boolean = false
                }

            val result = worker(updateAvailable(), store, settings = disabled).doWork()

            assertEquals(ListenableWorker.Result.success(), result)
            assertEquals(0, store.writes)
        }
}
