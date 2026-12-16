package eu.kanade.tachiyomi.ui.importlegacy

import eu.kanade.tachiyomi.core.data.RestoreIssue
import eu.kanade.tachiyomi.core.data.legacy.LegacyImport
import eu.kanade.tachiyomi.core.data.legacy.LegacyImportCheck
import eu.kanade.tachiyomi.core.data.legacy.LegacyImportLimitation
import eu.kanade.tachiyomi.core.data.legacy.LegacyImportReport
import eu.kanade.tachiyomi.core.data.legacy.LegacyImportResult
import kotlinx.coroutines.CompletableDeferred

internal class FakeLegacyImport : LegacyImport {
    var checkCalls = 0
        private set

    var importCalls = 0
        private set

    var checkResult: LegacyImportCheck =
        LegacyImportCheck.Available(version = 30, works = 3, categories = 2)

    var importResult: LegacyImportResult = LegacyImportResult.Imported(legacyImportReport())

    var checkFailure: Throwable? = null

    var importFailure: Throwable? = null

    var onImport: suspend () -> Unit = {}

    var importGate: CompletableDeferred<Unit>? = null

    val checkGates = mutableMapOf<Int, CompletableDeferred<LegacyImportCheck>>()

    override suspend fun check(): LegacyImportCheck {
        val call = checkCalls + 1

        checkCalls = call
        checkGates[call]?.let { gate ->
            return gate.await()
        }

        checkFailure?.let { error -> throw error }

        return checkResult
    }

    override suspend fun importLibrary(): LegacyImportResult {
        importCalls += 1
        importFailure?.let { error -> throw error }
        importGate?.await()
        onImport()

        return importResult
    }
}

internal fun legacyImportReport(
    works: Int = 3,
    chapters: Int = 7,
    ignored: Int = 0,
): LegacyImportReport =
    LegacyImportReport(
        version = 30,
        works = works,
        categories = 2,
        chapters = chapters,
        history = 1,
        tracks = 0,
        highlights = 1,
        mergedMembers = 0,
        searchMetadata = 0,
        omittedPluginStorageEntries = 0,
        ignored = List(ignored) { index -> RestoreIssue(location = "item-$index", reason = "ignored") },
        limitations = listOf(LegacyImportLimitation.CUSTOM_INFO_AND_COVERS),
    )
