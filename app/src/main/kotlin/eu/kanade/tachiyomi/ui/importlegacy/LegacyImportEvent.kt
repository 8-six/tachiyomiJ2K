package eu.kanade.tachiyomi.ui.importlegacy

import eu.kanade.tachiyomi.core.data.legacy.LegacyImportCheck
import eu.kanade.tachiyomi.core.data.legacy.LegacyImportResult

sealed interface LegacyImportEvent {
    data object OpenManually : LegacyImportEvent

    data object ImportClicked : LegacyImportEvent

    data object NotNowClicked : LegacyImportEvent

    data object DismissRequested : LegacyImportEvent

    data object CloseClicked : LegacyImportEvent

    data class AutoCheckCompleted(
        val check: LegacyImportCheck,
    ) : LegacyImportEvent

    data class CheckCompleted(
        val check: LegacyImportCheck,
    ) : LegacyImportEvent

    data class ImportCompleted(
        val result: LegacyImportResult,
    ) : LegacyImportEvent
}
