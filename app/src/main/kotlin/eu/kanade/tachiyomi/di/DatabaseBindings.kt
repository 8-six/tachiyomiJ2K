package eu.kanade.tachiyomi.di

import android.app.Application
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.core.backup.CategoryPreferences
import eu.kanade.tachiyomi.core.backup.LibraryBackup
import eu.kanade.tachiyomi.core.data.CategoryRepository
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.WorkFiles
import eu.kanade.tachiyomi.core.data.legacy.LegacyDatabaseImport
import eu.kanade.tachiyomi.core.data.legacy.LegacyDatabaseSource
import eu.kanade.tachiyomi.core.data.legacy.LegacyImport
import eu.kanade.tachiyomi.core.data.migration.MigrationDownloadRelocator
import eu.kanade.tachiyomi.core.data.migration.MigrationRepository
import eu.kanade.tachiyomi.core.data.migration.MigrationSourceFacts
import eu.kanade.tachiyomi.core.data.migration.MigrationStore
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.download.DownloadIndexStore
import eu.kanade.tachiyomi.core.download.DownloadSource
import eu.kanade.tachiyomi.core.download.DownloadWork
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.data.backup.AndroidBackupPreferenceStore
import eu.kanade.tachiyomi.data.backup.AndroidBackupSourcePreferenceProvider
import eu.kanade.tachiyomi.data.legacy.AndroidLegacyDatabaseSource
import eu.kanade.tachiyomi.data.legacy.LegacyImportWithSettings
import eu.kanade.tachiyomi.data.source.SavedSourceNames
import eu.kanade.tachiyomi.domain.library.LibrarySource
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineSource
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.extension.migration.ExtensionMigrationSource
import eu.kanade.tachiyomi.source.local.LocalSource
import eu.kanade.tachiyomi.source.local.LocalSourceStrings
import kotlinx.coroutines.CoroutineDispatcher

// A library update writes work after work; reading the whole library for each would never pause.
private const val LIBRARY_RELOAD_GAP_MILLIS = 500L

@BindingContainer
@ContributesTo(AppScope::class)
object DatabaseBindings {
    internal const val DATABASE_NAME = "tachi.db"

    // Android's own 2 MB window cannot hold a row with a picked cover, which may have 4 MB.
    internal const val CURSOR_WINDOW_BYTES = 6L * 1024L * 1024L
    private const val LEGACY_DATABASE_NAME = "tachiyomi.db"
    private const val LOCAL_SOURCE_LANGUAGE = "other"

    // The driver lives as long as the process; Android closes the database when the process dies.
    @Suppress("MissingUseCall")
    @Provides
    @SingleIn(AppScope::class)
    fun provideDatabase(application: Application): TachiDatabase =
        TachiDatabase(
            AndroidSqliteDriver(
                schema = TachiDatabase.Schema,
                context = application,
                name = DATABASE_NAME,
                callback =
                    object : AndroidSqliteDriver.Callback(TachiDatabase.Schema) {
                        override fun onConfigure(db: SupportSQLiteDatabase) {
                            super.onConfigure(db)
                            db.setForeignKeyConstraintsEnabled(true)
                        }
                    },
                windowSizeBytes = CURSOR_WINDOW_BYTES,
            ),
        )

    @Provides
    @SingleIn(AppScope::class)
    fun provideCategoryRepository(
        database: TachiDatabase,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): CategoryRepository = CategoryRepository(database = database, ioDispatcher = ioDispatcher)

    @Provides
    @SingleIn(AppScope::class)
    fun provideLibraryEditing(
        database: TachiDatabase,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
        workFiles: WorkFiles,
    ): LibraryEditingRepository =
        LibraryEditingRepository(database = database, ioDispatcher = ioDispatcher, workFiles = workFiles)

    @Provides
    @SingleIn(AppScope::class)
    fun provideLibraryRepository(
        database: TachiDatabase,
        sourceRegistry: SourceRegistry,
        downloadIndex: DownloadIndexStore,
        localStrings: LocalSourceStrings,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): LibraryRepository =
        LibraryRepository(
            database = database,
            ioDispatcher = ioDispatcher,
            sourceProvider = { sourceId -> librarySource(sourceRegistry, sourceId, localStrings.sourceName) },
            reloadGapMillis = LIBRARY_RELOAD_GAP_MILLIS,
            downloadedChapters = { key ->
                downloadIndex.getDownloadCount(
                    DownloadWork(
                        source = DownloadSource(id = key.sourceId, name = ""),
                        path = key.path,
                        title = "",
                    ),
                )
            },
        )

    private fun librarySource(
        registry: SourceRegistry,
        sourceId: Long,
        localName: String,
    ): LibrarySource =
        if (sourceId == LocalSource.ID) {
            LibrarySource(
                name = localName,
                languageTag = LOCAL_SOURCE_LANGUAGE,
                isLocal = true,
            )
        } else {
            registry.get(sourceId)?.let { source ->
                LibrarySource(name = source.name, languageTag = source.language)
            } ?: LibrarySource()
        }

    @Provides
    @SingleIn(AppScope::class)
    fun provideMigrationOnlineSource(
        sourceRegistry: SourceRegistry,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): MigrationOnlineSource = ExtensionMigrationSource(registry = sourceRegistry, ioDispatcher = ioDispatcher)

    @Provides
    @SingleIn(AppScope::class)
    fun provideMigrationRepository(
        database: TachiDatabase,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
        onlineSource: MigrationOnlineSource,
        downloadRelocator: MigrationDownloadRelocator,
        sources: MigrationSourceFacts,
    ): MigrationRepository =
        MigrationRepository(
            database = database,
            ioDispatcher = ioDispatcher,
            onlineSource = onlineSource,
            downloadRelocator = downloadRelocator,
            sources = sources,
        )

    @Provides
    fun bindMigrationStore(repository: MigrationRepository): MigrationStore = repository

    @Provides
    @SingleIn(AppScope::class)
    fun provideLibraryBackup(
        application: Application,
        library: LibraryRepository,
        sourceRegistry: SourceRegistry,
        sourceNames: SavedSourceNames,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): LibraryBackup =
        LibraryBackup(
            library = library,
            ioDispatcher = ioDispatcher,
            preferenceStore = AndroidBackupPreferenceStore(AndroidPreferenceStore(application)),
            sourcePreferenceProvider = AndroidBackupSourcePreferenceProvider(application, sourceRegistry),
            sourceNameProvider =
                sourceNames.backupProvider { sourceId ->
                    sourceRegistry.get(sourceId)?.name
                        ?: LocalSourceStrings().sourceName.takeIf { sourceId == LocalSource.ID }
                },
        )

    @Provides
    @SingleIn(AppScope::class)
    fun provideLegacyDatabaseSource(application: Application): LegacyDatabaseSource =
        AndroidLegacyDatabaseSource(
            databaseFile = application.getDatabasePath(LEGACY_DATABASE_NAME),
            cacheDirectory = application.cacheDir,
        )

    @Provides
    @SingleIn(AppScope::class)
    fun provideLegacyImport(
        application: Application,
        source: LegacyDatabaseSource,
        library: LibraryRepository,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): LegacyImport =
        LegacyImportWithSettings(
            library = LegacyDatabaseImport(source = source, library = library, ioDispatcher = ioDispatcher),
            settings = CategoryPreferences(AndroidBackupPreferenceStore(AndroidPreferenceStore(application))),
            ioDispatcher = ioDispatcher,
        )
}
