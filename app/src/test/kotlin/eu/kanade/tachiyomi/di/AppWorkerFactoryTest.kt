package eu.kanade.tachiyomi.di

import android.app.Application
import android.content.Context
import androidx.work.testing.TestListenableWorkerBuilder
import eu.kanade.tachiyomi.core.download.ChapterContentSource
import eu.kanade.tachiyomi.core.download.ChapterDownloadSource
import eu.kanade.tachiyomi.core.download.DownloadIndexStore
import eu.kanade.tachiyomi.core.download.DownloadLayout
import eu.kanade.tachiyomi.core.download.DownloadManager
import eu.kanade.tachiyomi.core.download.DownloadQueuePersistence
import eu.kanade.tachiyomi.core.download.DownloadQueueState
import eu.kanade.tachiyomi.core.download.DownloadTarget
import eu.kanade.tachiyomi.core.download.FileDownloadStorage
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.data.backup.BackupWorkerFactory
import eu.kanade.tachiyomi.data.download.DownloadNetworkStatus
import eu.kanade.tachiyomi.data.download.DownloadNotifier
import eu.kanade.tachiyomi.data.download.DownloadWorker
import eu.kanade.tachiyomi.data.download.DownloadWorkerFactory
import eu.kanade.tachiyomi.data.library.update.FakeLibraryUpdateDownloads
import eu.kanade.tachiyomi.data.library.update.FakeLibraryUpdateEngine
import eu.kanade.tachiyomi.data.library.update.FakeLibraryUpdateNotifier
import eu.kanade.tachiyomi.data.library.update.LibraryUpdateRunState
import eu.kanade.tachiyomi.data.library.update.LibraryUpdateRunner
import eu.kanade.tachiyomi.data.library.update.LibraryUpdateWorker
import eu.kanade.tachiyomi.data.library.update.LibraryUpdateWorkerFactory
import eu.kanade.tachiyomi.data.library.update.unusedWebhook
import eu.kanade.tachiyomi.data.track.DelayedTrackingUpdateWorkerFactory
import eu.kanade.tachiyomi.data.updater.AppUpdateWorkerFactory
import eu.kanade.tachiyomi.extension.ExtensionUpdateSettings
import eu.kanade.tachiyomi.extension.update.ExtensionUpdateInput
import eu.kanade.tachiyomi.extension.update.ExtensionUpdateSource
import eu.kanade.tachiyomi.extension.update.ExtensionUpdateWorker
import eu.kanade.tachiyomi.extension.update.ExtensionUpdateWorkerFactory
import eu.kanade.tachiyomi.ui.updater.appUpdateCheck
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class AppWorkerFactoryTest {
    private val application = RuntimeEnvironment.getApplication() as Application
    private val preferences =
        Preferences(
            AndroidPreferenceStore(
                application.getSharedPreferences("worker-factory-test-${System.nanoTime()}", Context.MODE_PRIVATE),
            ),
            PreferenceDefaults(),
        )

    @Test
    fun `composite factory dispatches the download, extension and library update workers`() {
        val factory =
            AppWorkerFactory(
                extensionUpdateFactory = extensionFactory(),
                downloadFactory = downloadFactory(),
                libraryUpdateFactory = libraryUpdateFactory(),
                // Lazy, so building the other workers never builds the tracker sync.
                trackingUpdateFactory = DelayedTrackingUpdateWorkerFactory(lazy { error("unused") }),
                backupFactory = BackupWorkerFactory(preferences = preferences, backup = lazy { error("unused") }),
                appUpdateFactory =
                    AppUpdateWorkerFactory(
                        check = appUpdateCheck(),
                        downloader = lazy { error("unused") },
                        scheduler = lazy { error("unused") },
                        preferences = preferences,
                    ),
            )

        val downloadWorker =
            TestListenableWorkerBuilder<DownloadWorker>(application)
                .setWorkerFactory(factory)
                .build()
        val extensionWorker =
            TestListenableWorkerBuilder<ExtensionUpdateWorker>(application)
                .setWorkerFactory(factory)
                .build()
        val libraryUpdateWorker =
            TestListenableWorkerBuilder<LibraryUpdateWorker>(application)
                .setWorkerFactory(factory)
                .build()

        assertEquals(DownloadWorker::class.java, downloadWorker.javaClass)
        assertEquals(ExtensionUpdateWorker::class.java, extensionWorker.javaClass)
        assertEquals(LibraryUpdateWorker::class.java, libraryUpdateWorker.javaClass)
    }

    private fun libraryUpdateFactory(): LibraryUpdateWorkerFactory {
        val runState = LibraryUpdateRunState()
        val notifier = FakeLibraryUpdateNotifier(application)

        return LibraryUpdateWorkerFactory(
            runner =
                lazy {
                    LibraryUpdateRunner(
                        engine = FakeLibraryUpdateEngine(),
                        preferences = preferences,
                        notifier = notifier,
                        downloads = FakeLibraryUpdateDownloads(),
                        runState = runState,
                        networkStatus = DownloadNetworkStatus { true },
                        widgets = {},
                        webhook = unusedWebhook(preferences),
                    )
                },
            runState = runState,
            notifier = notifier,
            sourcesReady = {},
        )
    }

    private fun downloadFactory(): DownloadWorkerFactory =
        DownloadWorkerFactory(
            manager =
                DownloadManager(
                    storage = FileDownloadStorage(File(application.filesDir, "factory-downloads-${System.nanoTime()}")),
                    layout = DownloadLayout(),
                    indexStore = DownloadIndexStore(),
                    source =
                        object : ChapterDownloadSource {
                            override fun resolve(target: DownloadTarget): ChapterContentSource? = null

                            override fun load(url: String): ByteArray = error("unused")
                        },
                    persistence = MemoryQueuePersistence(),
                    scope = CoroutineScope(UnconfinedTestDispatcher()),
                    ioDispatcher = UnconfinedTestDispatcher(),
                ),
            networkStatus = DownloadNetworkStatus { true },
            preferences = preferences,
            notifier =
                object : DownloadNotifier {
                    override fun showProgress(state: DownloadQueueState) = Unit

                    override fun onFinished(state: DownloadQueueState) = Unit

                    override fun warnMassDownload() = Unit

                    override fun dismissProgress() = Unit

                    override fun showPaused() = Unit

                    override fun dismissPaused() = Unit
                },
        )

    private fun extensionFactory(): ExtensionUpdateWorkerFactory =
        ExtensionUpdateWorkerFactory(
            source =
                object : ExtensionUpdateSource {
                    override suspend fun load(): ExtensionUpdateInput =
                        ExtensionUpdateInput(
                            installed = emptyList(),
                            available = emptyList(),
                            untrustedPackages = emptySet(),
                            isFetchFailed = false,
                        )
                },
            settings =
                object : ExtensionUpdateSettings {
                    override val isUpdateCheckEnabled: Boolean = false
                },
            autoInstaller = { emptySet() },
        )

    private class MemoryQueuePersistence : DownloadQueuePersistence {
        private var payload: String? = null

        override fun load(): String? = payload

        override fun save(payload: String) {
            this.payload = payload
        }
    }
}
