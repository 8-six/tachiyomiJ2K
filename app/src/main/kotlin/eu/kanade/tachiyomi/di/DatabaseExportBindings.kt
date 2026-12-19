package eu.kanade.tachiyomi.di

import android.app.Application
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.core.data.DatabaseExport
import eu.kanade.tachiyomi.core.database.TachiDatabase
import kotlinx.coroutines.CoroutineDispatcher
import java.io.File

@BindingContainer
@ContributesTo(AppScope::class)
object DatabaseExportBindings {
    private const val WORK_FOLDER = "database-export"

    // DatabaseExport closes each copy's driver once it has cleaned the copy.
    @Suppress("MissingUseCall")
    @Provides
    @SingleIn(AppScope::class)
    fun provideDatabaseExport(
        application: Application,
        database: TachiDatabase,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): DatabaseExport =
        DatabaseExport(
            database = database,
            databaseFile = application.getDatabasePath(DatabaseBindings.DATABASE_NAME),
            workDirectory = File(application.cacheDir, WORK_FOLDER),
            openCopy = { copy -> openCopy(application, copy) },
            ioDispatcher = ioDispatcher,
        )

    // Without WAL the copy opens with a single connection, which can fold its WAL away and run VACUUM.
    private fun openCopy(
        application: Application,
        copy: File,
    ): AndroidSqliteDriver =
        AndroidSqliteDriver(
            schema = TachiDatabase.Schema,
            context = application,
            name = copy.absolutePath,
            callback =
                object : AndroidSqliteDriver.Callback(TachiDatabase.Schema) {
                    override fun onConfigure(db: SupportSQLiteDatabase) {
                        super.onConfigure(db)
                        db.disableWriteAheadLogging()
                    }
                },
        )
}
