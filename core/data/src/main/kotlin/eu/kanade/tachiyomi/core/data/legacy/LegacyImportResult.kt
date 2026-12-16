package eu.kanade.tachiyomi.core.data.legacy

sealed interface LegacyImportResult {
    data class Imported(
        val report: LegacyImportReport,
    ) : LegacyImportResult

    data class Failed(
        val error: LegacyImportError,
    ) : LegacyImportResult
}
