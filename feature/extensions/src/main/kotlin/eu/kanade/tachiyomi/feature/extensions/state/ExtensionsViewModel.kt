package eu.kanade.tachiyomi.feature.extensions.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.preferences.Preference
import eu.kanade.tachiyomi.core.preferences.Preferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.logging.Level
import java.util.logging.Logger

/**
 * J2K's extension sheet (`ExtensionBottomPresenter`): the grouped list, installs and updates with their steps, Update
 * all, trust, and reading the repositories again.
 */
@Inject
@Suppress("TooGenericExceptionCaught") // A failed catalog call becomes a snackbar instead of a crash.
class ExtensionsViewModel(
    private val catalog: ExtensionsCatalog,
    private val missing: MissingSources,
    private val preferences: Preferences,
) : ViewModel() {
    private val _state =
        MutableStateFlow(
            ExtensionsUiState(isInstallingPrivately = preferences.extensionInstaller().get() == PRIVATE_INSTALLER),
        )
    private val search = MutableStateFlow(Search())
    private val installs = mutableMapOf<String, Job>()
    private val batch = InstallBatch()

    // Read once, so that an install that turns a language on does not move its group from under the finger.
    private val firstLanguages = preferences.enabledLanguages().get()
    private val logger = Logger.getLogger(ExtensionsViewModel::class.java.name)

    val state: StateFlow<ExtensionsUiState> = _state.asStateFlow()

    // J2K reads the repositories each time the sheet opens, so the list starts fresh.
    init {
        watch()
        refresh()
        catalog.runningInstalls().forEach { id -> install(id = id, name = null, isUpdate = false) }
    }

    @Suppress("CyclomaticComplexMethod", "LongMethod") // One flat branch per event; each action has its own handler.
    fun onEvent(event: ExtensionsEvent) {
        when (event) {
            is ExtensionsEvent.QueryChanged -> {
                search.update { current -> current.copy(query = event.query) }
                _state.update { state -> state.copy(query = event.query) }
            }

            is ExtensionsEvent.KindPicked -> {
                search.update { current -> current.copy(kind = event.kind) }
                _state.update { state -> state.copy(kind = event.kind) }
            }

            ExtensionsEvent.NsfwToggled -> {
                preferences.showNsfwSources().let { setting -> setting.set(!setting.get()) }
            }

            is ExtensionsEvent.OrderPicked -> {
                preferences.installedExtensionsOrder().set(event.order.value)
            }

            is ExtensionsEvent.Install -> {
                if (event.extension.state == ExtensionState.AVAILABLE) turnOnLanguage(event.extension.lang)

                install(event.extension)
            }

            is ExtensionsEvent.CancelInstall -> {
                cancelInstall(event.extension.id)
            }

            ExtensionsEvent.UpdateAll, ExtensionsEvent.UpdateAllConfirmed -> {
                val updates = _state.value.groups.updates
                // J2K asks once before the first "Update all"; with Shizuku nothing prompts.
                val isNoticeDue =
                    event == ExtensionsEvent.UpdateAll &&
                        !preferences.hasPromptedBeforeUpdateAll().get() &&
                        preferences.extensionInstaller().get() != SHIZUKU_INSTALLER

                if (event == ExtensionsEvent.UpdateAllConfirmed) preferences.hasPromptedBeforeUpdateAll().set(true)

                _state.update { state -> state.copy(isAskingUpdateAll = isNoticeDue && updates.isNotEmpty()) }

                if (!isNoticeDue) updates.forEach(::install)
            }

            ExtensionsEvent.UpdateAllDismissed -> {
                _state.update { state -> state.copy(isAskingUpdateAll = false) }
            }

            ExtensionsEvent.CancelInstalls -> {
                _state.value.steps.keys
                    .forEach(::cancelInstall)
            }

            is ExtensionsEvent.Trust -> {
                trust(event.extension)
            }

            is ExtensionsEvent.UninstallClicked -> {
                _state.update { state -> state.copy(confirmingUninstall = event.extension) }
            }

            ExtensionsEvent.UninstallDismissed -> {
                _state.update { state -> state.copy(confirmingUninstall = null) }
            }

            ExtensionsEvent.UninstallConfirmed -> {
                uninstall()
            }

            is ExtensionsEvent.GroupToggled -> {
                preferences.toggledExtensionGroups().toggle(event.group)
            }

            ExtensionsEvent.Refreshed -> {
                refresh()
            }

            ExtensionsEvent.MessageShown -> {
                _state.update { state -> state.copy(message = null) }
            }
        }
    }

    private fun watch() {
        viewModelScope.launch {
            preferences.extensionInstaller().changes().collect { mode ->
                _state.update { state -> state.copy(isInstallingPrivately = mode == PRIVATE_INSTALLER) }
            }
        }

        viewModelScope.launch {
            preferences.toggledExtensionGroups().changes().collect { groups ->
                _state.update { state -> state.copy(toggledGroups = groups) }
            }
        }

        val filters =
            combine(
                flow = search,
                flow2 = preferences.showNsfwSources().changes(),
                flow3 = preferences.installedExtensionsOrder().changes(),
            ) { current, isShowingNsfw, order ->
                ExtensionListFilter(
                    query = current.query,
                    kind = current.kind,
                    isShowingNsfw = isShowingNsfw,
                    order = InstalledOrder.fromStored(order),
                    firstLanguages = firstLanguages,
                )
            }

        // The list does not wait for the works without a source, which are known only after the first load.
        val missingSources = missing.sources.onStart { emit(emptyList()) }

        viewModelScope.launch {
            combine(flow = catalog.extensions, flow2 = missingSources, flow3 = filters) { extensions, missing, filter ->
                filter to ExtensionGroups.build(extensions = extensions, missing = missing, filter = filter)
            }.catch { error ->
                logger.log(Level.WARNING, "The extension list failed to load", error)
                emit(ExtensionListFilter() to ExtensionGroups())
            }.collect { (filter, groups) ->
                _state.update { state ->
                    state.copy(
                        isLoading = false,
                        groups = groups,
                        isShowingNsfw = filter.isShowingNsfw,
                        order = filter.order,
                        locale = filter.locale,
                    )
                }
            }
        }
    }

    // A second tap while one runs does nothing; a failed install keeps its error until it is tried again.
    private fun install(extension: ExtensionInfo) {
        install(
            id = extension.id,
            name = extension.name,
            isUpdate = extension.state == ExtensionState.HAS_UPDATE,
        )
    }

    private fun install(
        id: String,
        name: String?,
        isUpdate: Boolean,
    ) {
        if (_state.value.steps[id]?.isWorking == true) return

        batch.add(id = id, name = name, isUpdate = isUpdate, steps = _state.value.steps)
        setStep(id = id, step = InstallStep.PENDING)

        installs[id] = launchInstall(id = id, name = name)
    }

    private fun launchInstall(
        id: String,
        name: String?,
    ): Job =
        viewModelScope.launch {
            var last: InstallStep = InstallStep.PENDING

            try {
                catalog.install(id).collect { step ->
                    last = step
                    setStep(id = id, step = step)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.log(Level.WARNING, "Installing $id failed", e)
                last = InstallStep.ERROR
            }

            if (last == InstallStep.INSTALLED) {
                setStep(id = id, step = null)
            } else {
                setStep(id = id, step = InstallStep.ERROR)
                // A followed install has no row yet to take the name from.
                val listed = catalog.extensions.first().firstOrNull { extension -> extension.id == id }
                val shown = name ?: listed?.name ?: id

                _state.update { state -> state.copy(message = ExtensionsMessage.InstallFailed(shown)) }
            }
        }

    // The catalog stops the download and abandons the install session.
    private fun cancelInstall(id: String) {
        if (_state.value.steps[id]?.isWorking != true) return

        installs.remove(id)?.cancel()
        catalog.cancelInstall(id)
        batch.remove(id)
        setStep(id = id, step = null)
    }

    private fun trust(extension: ExtensionInfo) {
        viewModelScope.launch {
            try {
                catalog.trust(extension.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.log(Level.WARNING, "Trusting ${extension.id} failed", e)
                _state.update { state -> state.copy(message = ExtensionsMessage.TrustFailed(extension.name)) }
            }
        }
    }

    private fun uninstall() {
        val extension = _state.value.confirmingUninstall ?: return

        _state.update { state -> state.copy(confirmingUninstall = null) }

        viewModelScope.launch {
            try {
                catalog.uninstall(extension.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.log(Level.WARNING, "Uninstalling ${extension.id} failed", e)
                _state.update { state -> state.copy(message = ExtensionsMessage.UninstallFailed(extension.name)) }
            }
        }
    }

    // The sources of a language that is off are hidden, and this one was just asked for.
    private fun turnOnLanguage(lang: String) {
        val languages = preferences.enabledLanguages()

        if (lang.isNotBlank() && lang !in languages.get()) languages.set(languages.get() + lang)
    }

    private fun refresh() {
        if (_state.value.isRefreshing) return

        _state.update { state -> state.copy(isRefreshing = true) }

        viewModelScope.launch {
            val failed =
                try {
                    catalog.refresh()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    logger.log(Level.WARNING, "Reading the repositories failed", e)
                    1
                }

            _state.update { state ->
                state.copy(
                    isRefreshing = false,
                    message = if (failed > 0) ExtensionsMessage.RepositoriesFailed(failed) else state.message,
                )
            }
        }
    }

    private fun setStep(
        id: String,
        step: InstallStep?,
    ) {
        _state.update { state ->
            val steps = if (step == null) state.steps - id else state.steps + (id to step)

            state.copy(steps = steps, installing = batch.progress(steps))
        }
    }

    private data class Search(
        val query: String = "",
        val kind: KindFilter = KindFilter.ALL,
    )

    private companion object {
        // J2K's `extension_installer` values for Shizuku and a private install.
        const val SHIZUKU_INSTALLER = 1
        const val PRIVATE_INSTALLER = 2
    }
}

private fun Preference<Set<String>>.toggle(value: String) {
    val current = get()

    set(if (value in current) current - value else current + value)
}
