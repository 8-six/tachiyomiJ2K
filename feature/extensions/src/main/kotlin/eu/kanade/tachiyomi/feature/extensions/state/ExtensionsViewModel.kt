package eu.kanade.tachiyomi.feature.extensions.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.preferences.Preferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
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
    private val preferences: Preferences,
) : ViewModel() {
    private val _state =
        MutableStateFlow(
            ExtensionsUiState(isInstallingPrivately = preferences.extensionInstaller().get() == PRIVATE_INSTALLER),
        )
    private val search = MutableStateFlow(Search())
    private val installs = mutableMapOf<String, Job>()
    private val logger = Logger.getLogger(ExtensionsViewModel::class.java.name)

    val state: StateFlow<ExtensionsUiState> = _state.asStateFlow()

    // J2K reads the repositories each time the sheet opens, so the list starts fresh.
    init {
        watch()
        refresh()
        catalog.runningInstalls().forEach { id -> install(id = id, name = null) }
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

            is ExtensionsEvent.OrderPicked -> {
                preferences.installedExtensionsOrder().set(event.order.value)
            }

            is ExtensionsEvent.Install -> {
                install(id = event.extension.id, name = event.extension.name)
            }

            is ExtensionsEvent.CancelInstall -> {
                cancelInstall(event.extension)
            }

            ExtensionsEvent.UpdateAll, ExtensionsEvent.UpdateAllConfirmed -> {
                // J2K asks once before the first "Update all"; with Shizuku nothing prompts.
                val isNoticeDue =
                    event == ExtensionsEvent.UpdateAll &&
                        !preferences.hasPromptedBeforeUpdateAll().get() &&
                        preferences.extensionInstaller().get() != SHIZUKU_INSTALLER

                if (event == ExtensionsEvent.UpdateAllConfirmed) preferences.hasPromptedBeforeUpdateAll().set(true)

                _state.update { state -> state.copy(isAskingUpdateAll = isNoticeDue && updates().isNotEmpty()) }

                if (!isNoticeDue) updates().forEach { update -> install(id = update.id, name = update.name) }
            }

            is ExtensionsEvent.WebsiteClicked -> {}

            ExtensionsEvent.UpdateAllDismissed -> {
                _state.update { state -> state.copy(isAskingUpdateAll = false) }
            }

            ExtensionsEvent.CancelUpdates -> {
                updates().forEach(::cancelInstall)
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

            ExtensionsEvent.LanguagesClicked -> {
                _state.update { state -> state.copy(isPickingLanguages = true) }
            }

            ExtensionsEvent.LanguagesDismissed -> {
                _state.update { state -> state.copy(isPickingLanguages = false) }
            }

            is ExtensionsEvent.LanguageToggled -> {
                toggleLanguage(language = event.language, isEnabled = event.isEnabled)
            }

            ExtensionsEvent.Refreshed -> {
                refresh()
            }

            ExtensionsEvent.MessageShown -> {
                _state.update { state -> state.copy(message = null) }
            }
        }
    }

    private fun updates(): List<ExtensionInfo> =
        _state.value.sections
            .filterIsInstance<ExtensionSection.Updates>()
            .flatMap { section -> section.items }

    private fun watch() {
        viewModelScope.launch {
            preferences.extensionInstaller().changes().collect { mode ->
                _state.update { state -> state.copy(isInstallingPrivately = mode == PRIVATE_INSTALLER) }
            }
        }

        val filters =
            combine(
                flow = search,
                flow2 = preferences.enabledLanguages().changes(),
                flow3 = preferences.showNsfwSources().changes(),
                flow4 = preferences.installedExtensionsOrder().changes(),
            ) { current, languages, isShowingNsfw, order ->
                ExtensionListFilter(
                    query = current.query,
                    kind = current.kind,
                    enabledLanguages = languages,
                    isShowingNsfw = isShowingNsfw,
                    order = InstalledOrder.fromStored(order),
                )
            }

        viewModelScope.launch {
            combine(flow = catalog.extensions, flow2 = filters) { extensions, filter ->
                val enabledLanguages =
                    filter.enabledLanguages.mapTo(mutableSetOf()) { lang -> lang.ifBlank { OTHER_LANGUAGE } }

                val languages =
                    (
                        extensions.asSequence().map { extension -> extension.lang.ifBlank { OTHER_LANGUAGE } } +
                            enabledLanguages.asSequence()
                    ).distinct()
                        .sortedWith(languageOrder(enabled = enabledLanguages))
                        .toList()

                Listed(
                    sections = ExtensionSections.build(extensions = extensions, filter = filter),
                    isShowingKinds = extensions.map { extension -> extension.kind }.distinct().size > 1,
                    languages = languages,
                    enabledLanguages = enabledLanguages,
                )
            }.catch { error ->
                logger.log(Level.WARNING, "The extension list failed to load", error)
                emit(Listed())
            }.collect { listed ->
                _state.update { state ->
                    state.copy(
                        isLoading = false,
                        sections = listed.sections,
                        isShowingKinds = listed.isShowingKinds,
                        availableLanguages = listed.languages,
                        enabledLanguages = listed.enabledLanguages,
                    )
                }
            }
        }
    }

    // A second tap while one runs does nothing; a failed install keeps its error until it is tried again.
    private fun install(
        id: String,
        name: String?,
    ) {
        if (_state.value.steps[id]?.isWorking == true) return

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
    private fun cancelInstall(extension: ExtensionInfo) {
        if (_state.value.steps[extension.id]?.isWorking != true) return

        installs.remove(extension.id)?.cancel()
        catalog.cancelInstall(extension.id)
        setStep(id = extension.id, step = null)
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

    private fun toggleLanguage(
        language: String,
        isEnabled: Boolean,
    ) {
        val languages = preferences.enabledLanguages()
        val others = languages.get().filterNot { existing -> existing.ifBlank { OTHER_LANGUAGE } == language }.toSet()
        val updated = if (isEnabled) others + language else others

        languages.set(updated)
        _state.update { state -> state.copy(enabledLanguages = updated) }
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
            state.copy(steps = if (step == null) state.steps - id else state.steps + (id to step))
        }
    }

    private data class Search(
        val query: String = "",
        val kind: KindFilter = KindFilter.ALL,
    )

    private data class Listed(
        val sections: List<ExtensionSection> = emptyList(),
        val isShowingKinds: Boolean = false,
        val languages: List<String> = emptyList(),
        val enabledLanguages: Set<String> = emptySet(),
    )

    private companion object {
        const val OTHER_LANGUAGE = "other"

        // J2K's `extension_installer` values for Shizuku and a private install.
        const val SHIZUKU_INSTALLER = 1
        const val PRIVATE_INSTALLER = 2

        // J2K puts the languages on show first; "All" leads and "Other" closes the multi-language and unknown groups.
        fun languageOrder(enabled: Set<String>): Comparator<String> =
            compareBy<String> { lang -> lang !in enabled }.then(
                compareBy<String> { lang ->
                    when (lang) {
                        "all" -> 0
                        OTHER_LANGUAGE -> 2
                        else -> 1
                    }
                }.thenBy { lang -> lang },
            )
    }
}
