package eu.kanade.tachiyomi.di

import android.app.Application
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.migration.MigrationDownloadRelocator
import eu.kanade.tachiyomi.core.download.DownloadIndex
import eu.kanade.tachiyomi.core.download.DownloadLayout
import eu.kanade.tachiyomi.core.download.DownloadStorage
import eu.kanade.tachiyomi.core.download.FileDownloadIndexPersistence
import eu.kanade.tachiyomi.core.download.FileDownloadStorage
import eu.kanade.tachiyomi.core.download.OfflineChapterReader
import eu.kanade.tachiyomi.data.download.DownloadIndexStore
import eu.kanade.tachiyomi.data.download.downloadSourceName
import eu.kanade.tachiyomi.data.migration.AppMigrationDownloadRelocator
import eu.kanade.tachiyomi.extension.SourceRegistry
import kotlinx.coroutines.CoroutineDispatcher
import java.io.File

@BindingContainer
@ContributesTo(AppScope::class)
object DownloadBindings {
    private const val DOWNLOADS_DIR = "downloads"
    private const val DOWNLOAD_INDEX_FILE = "download-index"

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
        )

    @Provides
    @SingleIn(AppScope::class)
    fun provideDownloadStorage(application: Application): DownloadStorage =
        FileDownloadStorage(File(application.filesDir, DOWNLOADS_DIR))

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
}
