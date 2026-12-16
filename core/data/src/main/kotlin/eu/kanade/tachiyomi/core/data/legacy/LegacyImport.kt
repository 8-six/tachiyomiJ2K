package eu.kanade.tachiyomi.core.data.legacy

interface LegacyImport {
    suspend fun check(): LegacyImportCheck

    suspend fun importLibrary(): LegacyImportResult
}
