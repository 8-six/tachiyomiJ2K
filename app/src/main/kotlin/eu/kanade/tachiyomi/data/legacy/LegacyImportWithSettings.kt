package eu.kanade.tachiyomi.data.legacy

import eu.kanade.tachiyomi.core.backup.CategoryPreferences
import eu.kanade.tachiyomi.core.data.legacy.LegacyImport
import eu.kanade.tachiyomi.core.data.legacy.LegacyImportResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** Imports J2K's library and points J2K's settings, which stay on the phone, at the new numbers of its categories. */
class LegacyImportWithSettings(
    private val library: LegacyImport,
    private val settings: CategoryPreferences,
    private val ioDispatcher: CoroutineDispatcher,
) : LegacyImport by library {
    override suspend fun importLibrary(): LegacyImportResult {
        val result = library.importLibrary()
        val ids = if (result is LegacyImportResult.Imported) result.report.categoryIds else null

        if (ids != null) withContext(ioDispatcher) { settings.renumber(ids) }

        return result
    }
}
