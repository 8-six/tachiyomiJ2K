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
import eu.kanade.tachiyomi.core.download.FileDownloadIndexPersistence
import eu.kanade.tachiyomi.core.download.FileDownloadStorage
import eu.kanade.tachiyomi.data.migration.AppMigrationDownloadRelocator
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.source.local.LocalSource
import eu.kanade.tachiyomi.source.local.LocalSourceStrings
import kotlinx.coroutines.CoroutineDispatcher
import java.io.File

@BindingContainer
@ContributesTo(AppScope::class)
object DownloadBindings {
    private const val DOWNLOADS_DIR = "downloads"
    private const val DOWNLOAD_INDEX_FILE = "download-index"

    @Provides
    @SingleIn(AppScope::class)
    fun provideDownloadRelocator(
        application: Application,
        library: LibraryRepository,
        sourceRegistry: SourceRegistry,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): MigrationDownloadRelocator =
        AppMigrationDownloadRelocator(
            library = library,
            storage = FileDownloadStorage(File(application.filesDir, DOWNLOADS_DIR)),
            layout = DownloadLayout(),
            index = DownloadIndex(),
            indexPersistence = FileDownloadIndexPersistence(File(application.filesDir, DOWNLOAD_INDEX_FILE)),
            sourceNames = { sourceId -> sourceName(registry = sourceRegistry, sourceId = sourceId) },
            ioDispatcher = ioDispatcher,
        )

    private fun sourceName(
        registry: SourceRegistry,
        sourceId: Long,
    ): String? =
        if (sourceId == LocalSource.ID) {
            LocalSourceStrings().sourceName
        } else {
            registry.get(sourceId)?.name
        }
}
