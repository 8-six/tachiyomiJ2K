package eu.kanade.tachiyomi.core.data.legacy

sealed interface LegacyImportCheck {
    data object Absent : LegacyImportCheck

    data class Available(
        val version: Int,
        val works: Int,
        val categories: Int,
    ) : LegacyImportCheck

    data class Failed(
        val error: LegacyImportError,
    ) : LegacyImportCheck
}
