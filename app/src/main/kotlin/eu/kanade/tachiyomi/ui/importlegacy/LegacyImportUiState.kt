package eu.kanade.tachiyomi.ui.importlegacy

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.data.legacy.LegacyImportCheck
import eu.kanade.tachiyomi.core.data.legacy.LegacyImportError
import eu.kanade.tachiyomi.core.data.legacy.LegacyImportReport
import eu.kanade.tachiyomi.core.data.legacy.LegacyImportResult

@Immutable
sealed interface LegacyImportUiState {
    data object Checking : LegacyImportUiState

    @Immutable
    data class Available(
        val works: Int,
        val categories: Int,
    ) : LegacyImportUiState

    data object Importing : LegacyImportUiState

    @Immutable
    data class Done(
        val report: LegacyImportReport,
    ) : LegacyImportUiState

    @Immutable
    data class Failed(
        val error: LegacyImportError,
    ) : LegacyImportUiState

    data object NotFound : LegacyImportUiState

    data object Dismissed : LegacyImportUiState
}

fun LegacyImportUiState.reduce(event: LegacyImportEvent): LegacyImportUiState =
    when (event) {
        LegacyImportEvent.OpenManually -> reduceOpenManually()
        LegacyImportEvent.ImportClicked -> reduceImportClicked()
        LegacyImportEvent.NotNowClicked -> reduceNotNowClicked()
        LegacyImportEvent.DismissRequested -> reduceDismissRequested()
        LegacyImportEvent.CloseClicked -> reduceCloseClicked()
        is LegacyImportEvent.AutoCheckCompleted -> reduceAutoCheckCompleted(event.check)
        is LegacyImportEvent.CheckCompleted -> reduceCheckCompleted(event.check)
        is LegacyImportEvent.ImportCompleted -> reduceImportCompleted(event.result)
    }

private fun LegacyImportUiState.reduceOpenManually(): LegacyImportUiState =
    if (this == LegacyImportUiState.Importing) this else LegacyImportUiState.Checking

private fun LegacyImportUiState.reduceImportClicked(): LegacyImportUiState =
    if (this is LegacyImportUiState.Available) LegacyImportUiState.Importing else this

private fun LegacyImportUiState.reduceNotNowClicked(): LegacyImportUiState =
    if (this is LegacyImportUiState.Available) LegacyImportUiState.Dismissed else this

private fun LegacyImportUiState.reduceDismissRequested(): LegacyImportUiState =
    if (this == LegacyImportUiState.Importing) this else LegacyImportUiState.Dismissed

private fun LegacyImportUiState.reduceCloseClicked(): LegacyImportUiState =
    if (
        this is LegacyImportUiState.Done ||
        this is LegacyImportUiState.Failed ||
        this == LegacyImportUiState.NotFound
    ) {
        LegacyImportUiState.Dismissed
    } else {
        this
    }

private fun LegacyImportUiState.reduceAutoCheckCompleted(check: LegacyImportCheck): LegacyImportUiState {
    if (this !is LegacyImportUiState.Dismissed) return this

    return check.toState()
}

private fun LegacyImportUiState.reduceCheckCompleted(check: LegacyImportCheck): LegacyImportUiState {
    if (this !is LegacyImportUiState.Checking) return this

    return when (check) {
        LegacyImportCheck.Absent -> {
            LegacyImportUiState.NotFound
        }

        is LegacyImportCheck.Available -> {
            LegacyImportUiState.Available(works = check.works, categories = check.categories)
        }

        is LegacyImportCheck.Failed -> {
            LegacyImportUiState.Failed(error = check.error)
        }
    }
}

private fun LegacyImportUiState.reduceImportCompleted(result: LegacyImportResult): LegacyImportUiState {
    if (this != LegacyImportUiState.Importing) return this

    return when (result) {
        is LegacyImportResult.Imported -> {
            LegacyImportUiState.Done(report = result.report)
        }

        is LegacyImportResult.Failed -> {
            LegacyImportUiState.Failed(error = result.error)
        }
    }
}

private fun LegacyImportCheck.toState(): LegacyImportUiState =
    when (this) {
        LegacyImportCheck.Absent -> {
            LegacyImportUiState.Dismissed
        }

        is LegacyImportCheck.Available -> {
            LegacyImportUiState.Available(works = works, categories = categories)
        }

        is LegacyImportCheck.Failed -> {
            LegacyImportUiState.Failed(error = error)
        }
    }
