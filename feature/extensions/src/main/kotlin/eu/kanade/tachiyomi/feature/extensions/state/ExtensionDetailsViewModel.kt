package eu.kanade.tachiyomi.feature.extensions.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.kanade.tachiyomi.core.preferences.Preferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.logging.Level
import java.util.logging.Logger

/**
 * J2K's extension details: the header, the warnings, uninstall, update and trust, the extension's incognito switch
 * and a switch per source. The screen closes when the extension is gone, as J2K's presenter does after an uninstall.
 */
@Suppress("TooGenericExceptionCaught") // A failed catalog call becomes a snackbar instead of a crash.
class ExtensionDetailsViewModel(
    private val id: String,
    private val details: ExtensionDetailsCatalog,
    private val catalog: ExtensionsCatalog,
    preferences: Preferences,
) : ViewModel() {
    // J2K's `incognito_extensions`: the package names whose sources keep no reading history. A plugin uses its id.
    private val incognito = preferences.incognitoExtensions()
    private val _state = MutableStateFlow(ExtensionDetailsUiState())
    private var updateJob: Job? = null
    private val logger = Logger.getLogger(ExtensionDetailsViewModel::class.java.name)

    val state: StateFlow<ExtensionDetailsUiState> = _state.asStateFlow()

    init {
        watch()

        // An update started before this screen was left still runs.
        if (id in catalog.runningInstalls()) update()
    }

    @Suppress("CyclomaticComplexMethod") // One flat branch per event; each action has its own handler.
    fun onEvent(event: ExtensionDetailsEvent) {
        when (event) {
            ExtensionDetailsEvent.UninstallClicked -> {
                _state.update { state -> state.copy(isConfirmingUninstall = true) }
            }

            ExtensionDetailsEvent.UninstallDismissed -> {
                _state.update { state -> state.copy(isConfirmingUninstall = false) }
            }

            ExtensionDetailsEvent.UninstallConfirmed -> {
                uninstall()
            }

            ExtensionDetailsEvent.AppInfoClicked -> {
                details.openAppInfo(id)
            }

            ExtensionDetailsEvent.UpdateClicked -> {
                update()
            }

            ExtensionDetailsEvent.UpdateCancelled -> {
                updateJob?.cancel()
                _state.update { state -> state.copy(step = null) }
            }

            ExtensionDetailsEvent.TrustClicked -> {
                trust()
            }

            ExtensionDetailsEvent.EnableAllClicked -> {
                setAllSources(isEnabled = true)
            }

            ExtensionDetailsEvent.DisableAllClicked -> {
                setAllSources(isEnabled = false)
            }

            ExtensionDetailsEvent.ClearCookiesClicked -> {
                clearCookies()
            }

            ExtensionDetailsEvent.OpenRepoClicked -> {
                openRepo()
            }

            is ExtensionDetailsEvent.IncognitoToggled -> {
                val others = incognito.get() - id

                incognito.set(if (event.isEnabled) others + id else others)
            }

            is ExtensionDetailsEvent.SourceToggled -> {
                viewModelScope.launch { details.setSourceEnabled(event.sourceId, event.isEnabled) }
            }

            ExtensionDetailsEvent.MessageShown -> {
                _state.update { state -> state.copy(message = null) }
            }
        }
    }

    private fun watch() {
        val current =
            details.details(id).catch { error ->
                logger.log(Level.WARNING, "The details of $id failed to load", error)
                emit(null)
            }

        viewModelScope.launch { current.collect(::show) }
        viewModelScope.launch {
            incognito
                .changes()
                .onStart { emit(incognito.get()) }
                .collect { packages -> _state.update { state -> state.copy(isIncognito = id in packages) } }
        }
    }

    private fun show(current: ExtensionDetails?) {
        _state.update { state -> state.copy(isLoading = false, details = current, isGone = current == null) }
    }

    private fun uninstall() {
        _state.update { state -> state.copy(isConfirmingUninstall = false) }

        viewModelScope.launch {
            try {
                details.uninstall(id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.log(Level.WARNING, "Uninstalling $id failed", e)
                _state.update { state -> state.copy(message = ExtensionsMessage.UninstallFailed(name())) }
            }
        }
    }

    // A second tap while one runs does nothing; the step clears once the update is installed.
    private fun update() {
        if (_state.value.step?.isWorking == true) return

        _state.update { state -> state.copy(step = InstallStep.PENDING) }
        updateJob = launchUpdate()
    }

    private fun launchUpdate(): Job =
        viewModelScope.launch {
            var last: InstallStep = InstallStep.PENDING

            try {
                catalog.install(id).collect { step ->
                    last = step
                    _state.update { state -> state.copy(step = step) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.log(Level.WARNING, "Updating $id failed", e)
                last = InstallStep.ERROR
            }

            if (last == InstallStep.INSTALLED) {
                _state.update { state -> state.copy(step = null) }
            } else {
                _state.update { state ->
                    state.copy(step = InstallStep.ERROR, message = ExtensionsMessage.InstallFailed(name()))
                }
            }
        }

    private fun trust() {
        viewModelScope.launch {
            try {
                catalog.trust(id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.log(Level.WARNING, "Trusting $id failed", e)
                _state.update { state -> state.copy(message = ExtensionsMessage.TrustFailed(name())) }
            }
        }
    }

    private fun setAllSources(isEnabled: Boolean) {
        val current = _state.value.details ?: return
        val sourceIds = current.sources.map { source -> source.id }

        if (sourceIds.isEmpty()) return

        viewModelScope.launch { details.setSourcesEnabled(sourceIds = sourceIds, isEnabled = isEnabled) }
    }

    private fun clearCookies() {
        val current = _state.value.details ?: return
        val urls =
            current.sources
                .asSequence()
                .mapNotNull { source -> source.baseUrl }
                .distinct()
                .toList()

        viewModelScope.launch {
            try {
                val cleared = details.clearCookies(urls)

                _state.update { state -> state.copy(message = ExtensionsMessage.CookiesCleared(cleared)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.log(Level.WARNING, "Clearing the cookies of $id failed", e)
                _state.update { state -> state.copy(message = ExtensionsMessage.CookiesClearFailed) }
            }
        }
    }

    private fun openRepo() {
        val url = _state.value.details?.repoUrl ?: return

        details.openUrl(url)
    }

    private fun name(): String {
        val current = _state.value.details ?: return id

        return current.info.name
    }
}
