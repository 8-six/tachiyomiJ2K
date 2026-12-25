package eu.kanade.tachiyomi.core.data.legacy

import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.LibraryRestoreOutcome
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.IOException
import java.sql.SQLException

class LegacyDatabaseImport(
    private val source: LegacyDatabaseSource,
    private val library: LibraryRepository,
    private val ioDispatcher: CoroutineDispatcher,
) : LegacyImport {
    private val planner = LegacyImportPlanner()

    override suspend fun check(): LegacyImportCheck =
        withContext(ioDispatcher) {
            try {
                useReader { reader ->
                    if (reader == null) {
                        LegacyImportCheck.Absent
                    } else {
                        val schema = LegacySchemaValidator.validate(reader)

                        LegacyImportCheck.Available(
                            version = schema.version,
                            works = countRows(reader, "mangas"),
                            categories = countRows(reader, "categories"),
                        )
                    }
                }
            } catch (error: LegacyDatabaseException) {
                LegacyImportCheck.Failed(error.error)
            } catch (error: IOException) {
                LegacyImportCheck.Failed(LegacyImportError.Io(error.message ?: "I/O error"))
            } catch (error: SQLException) {
                LegacyImportCheck.Failed(LegacyImportError.Io(error.message ?: "SQL error"))
            }
        }

    override suspend fun importLibrary(): LegacyImportResult =
        withContext(ioDispatcher) {
            try {
                importLibraryInContext()
            } catch (error: LegacyDatabaseException) {
                LegacyImportResult.Failed(error.error)
            } catch (error: IOException) {
                LegacyImportResult.Failed(LegacyImportError.Io(error.message ?: "I/O error"))
            } catch (error: SQLException) {
                LegacyImportResult.Failed(
                    LegacyImportError.Io("Could not write tachi.db: ${error.message ?: "SQL error"}"),
                )
            }
        }

    private suspend fun importLibraryInContext(): LegacyImportResult {
        val plan =
            useReader { reader ->
                if (reader == null) {
                    throw LegacyDatabaseException(LegacyImportError.Io("tachiyomi.db was not found"))
                }

                planner.plan(reader)
            }

        val isFirstImport = library.categoryIds().isEmpty()
        val outcome = restoreLibrary(plan = plan)
        val report = buildReport(plan = plan, outcome = outcome)

        return LegacyImportResult.Imported(
            if (isFirstImport) report.copy(categoryIds = newCategoryIds(plan)) else report,
        )
    }

    private suspend fun newCategoryIds(plan: LegacyImportPlan): Map<Long, Long> {
        val ids = library.categoryIds()

        return plan.categoryKeysByLegacyId.entries
            .mapNotNull { (legacyId, key) -> ids[key]?.let { id -> legacyId to id } }
            .toMap()
    }

    @Suppress("TooGenericExceptionCaught") // Any target runtime failure maps to Io while cancellation still propagates.
    private suspend fun restoreLibrary(plan: LegacyImportPlan): LibraryRestoreOutcome =
        try {
            library.restoreWithSearchMetadata(state = plan.state, searchMetadata = plan.searchMetadata)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            throw LegacyDatabaseException(
                LegacyImportError.Io("Could not write tachi.db: ${error.message ?: error.javaClass.simpleName}"),
                error,
            )
        }

    @Suppress("MissingUseCall") // The nullable reader is passed to use below when it is present.
    private fun <T> useReader(block: (LegacyDatabaseReader?) -> T): T {
        val reader = source.openReadOnly() ?: return block(null)

        return reader.use(block)
    }

    private fun countRows(
        reader: LegacyDatabaseReader,
        table: String,
    ): Int {
        val row = reader.query("SELECT COUNT(*) AS count FROM $table").single().withTable(table)

        return row.requireInt("count")
    }

    private fun buildReport(
        plan: LegacyImportPlan,
        outcome: LibraryRestoreOutcome,
    ): LegacyImportReport {
        val acceptedKeys = outcome.acceptedKeys
        val acceptedRecords = plan.state.works.filter { record -> record.work.key in acceptedKeys }

        return LegacyImportReport(
            version = plan.version,
            works = outcome.summary.restoredWorks,
            categories = outcome.summary.restoredCategories,
            chapters = outcome.summary.restoredChapters,
            history = outcome.summary.restoredHistoryEntries,
            tracks = outcome.summary.restoredTracks,
            highlights = acceptedRecords.sumOf { record -> record.highlights.size },
            mergedMembers = outcome.restoredMergedMembers,
            searchMetadata = outcome.restoredSearchMetadata,
            omittedPluginStorageEntries = plan.omittedPluginStorageEntries,
            ignored = plan.ignored + outcome.summary.ignored,
            limitations = plan.limitations,
        )
    }
}
