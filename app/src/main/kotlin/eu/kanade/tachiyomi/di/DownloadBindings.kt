package eu.kanade.tachiyomi.di

import android.app.Application
import android.util.Log
import androidx.work.WorkManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.migration.MigrationDownloadRelocator
import eu.kanade.tachiyomi.core.data.update.DownloadRenames
import eu.kanade.tachiyomi.core.download.DownloadConcurrency
import eu.kanade.tachiyomi.core.download.DownloadFormat
import eu.kanade.tachiyomi.core.download.DownloadIndex
import eu.kanade.tachiyomi.core.download.DownloadIndexStore
import eu.kanade.tachiyomi.core.download.DownloadLayout
import eu.kanade.tachiyomi.core.download.DownloadManager
import eu.kanade.tachiyomi.core.download.DownloadOptions
import eu.kanade.tachiyomi.core.download.DownloadStorage
import eu.kanade.tachiyomi.core.download.FileDownloadIndexPersistence
import eu.kanade.tachiyomi.core.download.FileDownloadQueuePersistence
import eu.kanade.tachiyomi.core.download.OfflineChapterReader
import eu.kanade.tachiyomi.core.download.TallImageSplitter
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.data.download.AndroidDownloadNotifier
import eu.kanade.tachiyomi.data.download.AndroidTallImageSplitter
import eu.kanade.tachiyomi.data.download.AppChapterDownloadSource
import eu.kanade.tachiyomi.data.download.AppDownloadIndexRefresher
import eu.kanade.tachiyomi.data.download.AppDownloadRenames
import eu.kanade.tachiyomi.data.download.DownloadFolderFollower
import eu.kanade.tachiyomi.data.download.DownloadNetworkStatus
import eu.kanade.tachiyomi.data.download.DownloadNotifier
import eu.kanade.tachiyomi.data.download.DownloadStorageSelector
import eu.kanade.tachiyomi.data.download.DownloadWorkScheduler
import eu.kanade.tachiyomi.data.download.SafDownloadStorage
import eu.kanade.tachiyomi.data.download.downloadSourceName
import eu.kanade.tachiyomi.data.extension.ExtensionStartup
import eu.kanade.tachiyomi.data.migration.AppMigrationDownloadRelocator
import eu.kanade.tachiyomi.extension.SourceRegistry
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import java.io.File

@BindingContainer
@ContributesTo(AppScope::class)
object DownloadBindings {
    private const val DOWNLOAD_QUEUE_FILE = "download-queue"
    private const val DOWNLOAD_INDEX_FILE = "download-index"
    private const val DOWNLOAD_FOLDER_FILE = "download-index-folder"
    private const val INTERNAL_FOLDER = "internal"
    private const val TAG = "TachiDownload"

    @Provides
    @SingleIn(AppScope::class)
    fun provideDownloadIndex(): DownloadIndex = DownloadIndex()

    @Provides
    @SingleIn(AppScope::class)
    fun provideDownloadIndexStore(
        application: Application,
        downloadIndex: DownloadIndex,
    ): DownloadIndexStore =
        DownloadIndexStore(
            index = downloadIndex,
            persistence = FileDownloadIndexPersistence(File(application.filesDir, DOWNLOAD_INDEX_FILE)),
            logWarning = { message, error -> Log.w(TAG, message, error) },
        )

    @Provides
    @SingleIn(AppScope::class)
    fun provideDownloadStorage(
        application: Application,
        preferences: Preferences,
    ): DownloadStorage = DownloadStorageSelector(application, preferences).select()

    // The works' folders are named after their sources, so the extensions are loaded first.
    @Provides
    @SingleIn(AppScope::class)
    fun provideDownloadFolderFollower(
        application: Application,
        storage: DownloadStorage,
        refresher: AppDownloadIndexRefresher,
        extensions: ExtensionStartup,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): DownloadFolderFollower =
        DownloadFolderFollower(
            marker = File(application.filesDir, DOWNLOAD_FOLDER_FILE),
            folder = (storage as? SafDownloadStorage)?.run { tree.toString() } ?: INTERNAL_FOLDER,
            ioDispatcher = ioDispatcher,
        ) {
            extensions.awaitFirstLoad()
            refresher.refresh(isOtherFolder = true)
        }

    @Provides
    @SingleIn(AppScope::class)
    fun provideDownloadLayout(): DownloadLayout = DownloadLayout()

    @Provides
    @SingleIn(AppScope::class)
    fun provideOfflineChapterReader(
        storage: DownloadStorage,
        layout: DownloadLayout,
    ): OfflineChapterReader = OfflineChapterReader(storage = storage, layout = layout)

    @Suppress("LongParameterList") // Receives the download storage collaborators from the app graph.
    @Provides
    @SingleIn(AppScope::class)
    fun provideDownloadRelocator(
        library: LibraryRepository,
        storage: DownloadStorage,
        layout: DownloadLayout,
        sourceRegistry: SourceRegistry,
        indexStore: DownloadIndexStore,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): MigrationDownloadRelocator =
        AppMigrationDownloadRelocator(
            library = library,
            storage = storage,
            layout = layout,
            indexStore = indexStore,
            sourceNames = { sourceId -> downloadSourceName(registry = sourceRegistry, sourceId = sourceId) },
            ioDispatcher = ioDispatcher,
        )

    @Provides
    @SingleIn(AppScope::class)
    fun provideDownloadRenames(
        manager: DownloadManager,
        sourceRegistry: SourceRegistry,
    ): DownloadRenames =
        AppDownloadRenames(
            manager = manager,
            sourceNames = { sourceId -> downloadSourceName(registry = sourceRegistry, sourceId = sourceId) },
        )

    @Suppress("LongParameterList") // One provider for the manager's graph collaborators.
    @Provides
    @SingleIn(AppScope::class)
    fun provideDownloadManager(
        application: Application,
        storage: DownloadStorage,
        layout: DownloadLayout,
        indexStore: DownloadIndexStore,
        source: AppChapterDownloadSource,
        preferences: Preferences,
        networkStatus: DownloadNetworkStatus,
        @ApplicationScope scope: CoroutineScope,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): DownloadManager {
        val splitter =
            AndroidTallImageSplitter(
                storage = storage,
                enabled = { preferences.splitTallImages().get() },
            )

        return DownloadManager(
            storage = storage,
            layout = layout,
            indexStore = indexStore,
            source = source,
            persistence = FileDownloadQueuePersistence(File(application.filesDir, DOWNLOAD_QUEUE_FILE)),
            scope = scope,
            ioDispatcher = ioDispatcher,
            concurrency = downloadConcurrency(preferences),
            options = downloadOptions(preferences = preferences, splitter = splitter),
            logError = { message, error -> Log.w(TAG, message, error) },
            networkAllowed = { networkStatus.isAllowed(preferences.downloadOnlyOverWifi().get()) },
            concurrencyProvider = { downloadConcurrency(preferences) },
            optionsProvider = { downloadOptions(preferences = preferences, splitter = splitter) },
        )
    }

    @Provides
    @SingleIn(AppScope::class)
    fun provideDownloadWorkScheduler(
        application: Application,
        preferences: Preferences,
    ): DownloadWorkScheduler = DownloadWorkScheduler(WorkManager.getInstance(application), preferences)

    @Provides
    @SingleIn(AppScope::class)
    fun provideDownloadNotifier(
        application: Application,
        preferences: Preferences,
        networkStatus: DownloadNetworkStatus,
    ): DownloadNotifier =
        AndroidDownloadNotifier(
            context = application,
            preferences = preferences,
            isWaitingForWifi = {
                preferences.downloadOnlyOverWifi().get() && !networkStatus.isAllowed(onlyOverWifi = true)
            },
        )
}

internal fun downloadConcurrency(preferences: Preferences): DownloadConcurrency {
    val sources = preferences.numberOfConcurrentSourceDownloads().get()
    val pages = preferences.numberOfConcurrentPageDownloads().get()

    return DownloadConcurrency(
        maxConcurrentSources =
            sources.takeIf { it in DownloadConcurrency.SOURCE_LIMIT }
                ?: DownloadConcurrency.DEFAULT_MAX_CONCURRENT_SOURCES,
        maxConcurrentPages =
            pages.takeIf { it in DownloadConcurrency.PAGE_LIMIT }
                ?: DownloadConcurrency.DEFAULT_MAX_CONCURRENT_PAGES,
    )
}

internal fun downloadOptions(
    preferences: Preferences,
    splitter: TallImageSplitter,
): DownloadOptions =
    DownloadOptions(
        format = if (preferences.saveChaptersAsCBZ().get()) DownloadFormat.CBZ else DownloadFormat.DIRECTORY,
        tallImageSplitter = splitter,
    )
