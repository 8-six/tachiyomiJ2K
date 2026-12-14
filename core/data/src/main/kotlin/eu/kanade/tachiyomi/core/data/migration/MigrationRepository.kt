package eu.kanade.tachiyomi.core.data.migration

import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.domain.migration.MigrationPlan
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.sql.SQLException

class MigrationRepository(
    database: TachiDatabase,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val libraryQueries = database.libraryQueries
    private val writer =
        MigrationPlanWriter(
            queries = libraryQueries,
            migrationQueries = database.migrationQueries,
        )

    suspend fun apply(plan: MigrationPlan): Result<MigrationApplyReport> =
        withContext(ioDispatcher) {
            try {
                val report = libraryQueries.transactionWithResult { writer.apply(plan) }

                Result.success(report)
            } catch (error: SQLException) {
                Result.failure(error)
            } catch (error: MigrationPlanRejectedException) {
                Result.failure(error)
            }
        }
}
