package eu.kanade.tachiyomi.ui.importlegacy

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.legacy.LegacyImport
import eu.kanade.tachiyomi.core.data.legacy.LegacyImportCheck
import eu.kanade.tachiyomi.core.data.legacy.LegacyImportError
import eu.kanade.tachiyomi.core.data.legacy.LegacyImportResult
import eu.kanade.tachiyomi.core.preferences.PreferenceStore
import eu.kanade.tachiyomi.di.IoDispatcher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.logging.Level
import java.util.logging.Logger

internal const val LEGACY_IMPORT_PROMPT_DISMISSED_KEY = "legacy_import_prompt_dismissed"

@Inject
class LegacyImportViewModel(
    private val legacyImport: LegacyImport,
    private val library: LibraryRepository,
    private val preferenceStore: PreferenceStore,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val _state = MutableStateFlow<LegacyImportUiState>(LegacyImportUiState.Dismissed)

    val state: StateFlow<LegacyImportUiState> = _state.asStateFlow()

    private var checkJob: Job? = null

    private var checkGeneration = 0L

    init {
        checkJob = startAutomaticCheck()
    }

    fun onEvent(event: LegacyImportEvent) {
        when (event) {
            LegacyImportEvent.OpenManually -> {
                openManually()
            }

            LegacyImportEvent.ImportClicked -> {
                startImport()
            }

            LegacyImportEvent.NotNowClicked -> {
                notNow()
            }

            LegacyImportEvent.DismissRequested -> {
                dismissRequested()
            }

            LegacyImportEvent.CloseClicked -> {
                close()
            }

            is LegacyImportEvent.AutoCheckCompleted,
            is LegacyImportEvent.CheckCompleted,
            is LegacyImportEvent.ImportCompleted,
            -> {
                _state.update { it.reduce(event) }
            }
        }
    }

    private fun openManually() {
        if (_state.value == LegacyImportUiState.Importing) {
            return
        }

        val generation = ++checkGeneration

        _state.update { it.reduce(LegacyImportEvent.OpenManually) }
        checkJob =
            viewModelScope.launch {
                val check = performCheck()

                if (generation == checkGeneration) {
                    onEvent(LegacyImportEvent.CheckCompleted(check))
                }
            }
    }

    private fun startAutomaticCheck(): Job {
        val generation = ++checkGeneration

        return viewModelScope.launch {
            if (shouldRunAutomaticCheck() && generation == checkGeneration) {
                val check = performCheck()

                if (generation == checkGeneration) {
                    onEvent(LegacyImportEvent.AutoCheckCompleted(check))
                }
            }
        }
    }

    @Suppress("TooGenericExceptionCaught") // A read failure must not crash startup; cancellation rethrows.
    private suspend fun shouldRunAutomaticCheck(): Boolean =
        try {
            val isDismissed =
                withContext(ioDispatcher) {
                    preferenceStore.getBoolean(LEGACY_IMPORT_PROMPT_DISMISSED_KEY, false).get()
                }

            if (isDismissed) {
                false
            } else {
                !library.hasFavoriteWorks()
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            logger.log(Level.WARNING, "Cannot read legacy import state; staying dismissed", error)
            false
        }

    private fun startImport() {
        if (_state.value !is LegacyImportUiState.Available) {
            return
        }

        _state.update { it.reduce(LegacyImportEvent.ImportClicked) }
        viewModelScope.launch {
            val result = performImport()

            if (result is LegacyImportResult.Imported) {
                persistDismissed()
            }

            onEvent(LegacyImportEvent.ImportCompleted(result))
        }
    }

    private fun notNow() {
        if (_state.value !is LegacyImportUiState.Available) {
            return
        }

        _state.update { it.reduce(LegacyImportEvent.NotNowClicked) }
        viewModelScope.launch {
            persistDismissed()
        }
    }

    private fun dismissRequested() {
        val current = _state.value

        if (current == LegacyImportUiState.Importing || current is LegacyImportUiState.Dismissed) {
            return
        }

        if (current is LegacyImportUiState.Checking) {
            checkJob?.cancel()
            checkGeneration += 1
        }

        _state.update { it.reduce(LegacyImportEvent.DismissRequested) }

        if (current is LegacyImportUiState.Done) {
            viewModelScope.launch {
                persistDismissed()
            }
        }
    }

    private fun close() {
        val current = _state.value

        if (
            current !is LegacyImportUiState.Done &&
            current !is LegacyImportUiState.Failed &&
            current != LegacyImportUiState.NotFound
        ) {
            return
        }

        _state.update { it.reduce(LegacyImportEvent.CloseClicked) }

        if (current is LegacyImportUiState.Done) {
            viewModelScope.launch {
                persistDismissed()
            }
        }
    }

    @Suppress("TooGenericExceptionCaught") // Runtime failures map to typed errors; cancellation rethrows.
    private suspend fun performCheck(): LegacyImportCheck =
        try {
            legacyImport.check()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            logger.log(Level.WARNING, "Legacy import check failed unexpectedly", error)
            LegacyImportCheck.Failed(LegacyImportError.Io(error.message ?: error.javaClass.simpleName))
        }

    @Suppress("TooGenericExceptionCaught") // Runtime failures map to typed errors; cancellation rethrows.
    private suspend fun performImport(): LegacyImportResult =
        try {
            legacyImport.importLibrary()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            logger.log(Level.WARNING, "Legacy import failed unexpectedly", error)
            LegacyImportResult.Failed(LegacyImportError.Io(error.message ?: error.javaClass.simpleName))
        }

    private suspend fun persistDismissed() {
        withContext(ioDispatcher) {
            preferenceStore.getBoolean(LEGACY_IMPORT_PROMPT_DISMISSED_KEY, false).set(true)
        }
    }

    private companion object {
        private val logger: Logger = Logger.getLogger(LegacyImportViewModel::class.java.name)
    }
}
