package eu.kanade.tachiyomi.di

import android.app.Application
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.core.backup.BackupSourceNameProvider
import eu.kanade.tachiyomi.core.backup.LibraryBackup
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.legacy.LegacyDatabaseImport
import eu.kanade.tachiyomi.core.data.legacy.LegacyDatabaseSource
import eu.kanade.tachiyomi.core.data.legacy.LegacyImport
import eu.kanade.tachiyomi.core.data.migration.MigrationDownloadRelocator
import eu.kanade.tachiyomi.core.data.migration.MigrationRepository
import eu.kanade.tachiyomi.core.data.migration.MigrationStore
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.data.backup.AndroidBackupPreferenceStore
import eu.kanade.tachiyomi.data.backup.AndroidBackupSourcePreferenceProvider
import eu.kanade.tachiyomi.data.legacy.AndroidLegacyDatabaseSource
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineSource
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.extension.migration.ExtensionMigrationSource
import eu.kanade.tachiyomi.source.local.LocalSource
import eu.kanade.tachiyomi.source.local.LocalSourceStrings
import kotlinx.coroutines.CoroutineDispatcher

@BindingContainer
@ContributesTo(AppScope::class)
object DatabaseBindings {
    private const val DATABASE_NAME = "tachi.db"
    private const val LEGACY_DATABASE_NAME = "tachiyomi.db"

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
            ),
        )

    @Provides
    @SingleIn(AppScope::class)
    fun provideLibraryRepository(
        database: TachiDatabase,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): LibraryRepository = LibraryRepository(database, ioDispatcher)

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
    ): MigrationRepository =
        MigrationRepository(
            database = database,
            ioDispatcher = ioDispatcher,
            onlineSource = onlineSource,
            downloadRelocator = downloadRelocator,
        )

    @Provides
    fun bindMigrationStore(repository: MigrationRepository): MigrationStore = repository

    @Provides
    @SingleIn(AppScope::class)
    fun provideLibraryBackup(
        application: Application,
        library: LibraryRepository,
        sourceRegistry: SourceRegistry,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): LibraryBackup =
        LibraryBackup(
            library = library,
            ioDispatcher = ioDispatcher,
            preferenceStore = AndroidBackupPreferenceStore(AndroidPreferenceStore(application)),
            sourcePreferenceProvider = AndroidBackupSourcePreferenceProvider(application, sourceRegistry),
            sourceNameProvider =
                BackupSourceNameProvider { sourceId ->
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
        source: LegacyDatabaseSource,
        library: LibraryRepository,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): LegacyImport = LegacyDatabaseImport(source = source, library = library, ioDispatcher = ioDispatcher)
}
