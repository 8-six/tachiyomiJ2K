package eu.kanade.tachiyomi.feature.settings.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.preferences.PreferenceKeys
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.feature.settings.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.logging.Level
import java.util.logging.Logger

// The preferences and each app service a settings page reads or runs, and the work each one does.
@Inject
@Suppress("LongParameterList", "TooManyFunctions")
class SettingsViewModel(
    preferences: Preferences,
    private val shizuku: ShizukuInstallCheck,
    private val trust: ExtensionTrustRevoker = ExtensionTrustRevoker {},
    private val history: SettingsHistoryCleaner = SettingsHistoryCleaner {},
    // Before categories, so a trailing lambda still means the categories.
    private val authenticator: SettingsAuthenticator = SettingsAuthenticator { true },
    private val stores: SettingsExtensionStores = SettingsExtensionStores { emptyFlow() },
    private val downloadUsage: SettingsDownloadUsage = SettingsDownloadUsage { 0L },
    private val lutImporter: SettingsLutImporter = SettingsLutImporter { null },
    novelFonts: SettingsNovelFonts = SettingsNovelFonts.None,
    private val catalogueSources: SettingsCatalogueSources = SettingsCatalogueSources { emptyList() },
    private val categories: SettingsLibraryCategories = SettingsLibraryCategories { emptyList() },
) : ViewModel() {
    private val bindings = SettingsPreferenceBindings(preferences)
    private val mutableState = MutableStateFlow(bindings.load())
    private val novelFontActions = SettingsNovelFontActions(novelFonts, viewModelScope, ::change)
    private var authentication: Job? = null
    private val logger = Logger.getLogger(SettingsViewModel::class.java.name)

    val state: StateFlow<SettingsUiState> = mutableState.asStateFlow()

    init {
        // Every settings page has its own view model, so a change made on one page reaches the others here.
        viewModelScope.launch { bindings.changes().collect { reload() } }
        viewModelScope.launch {
            stores.count().collect { count ->
                mutableState.update { current -> current.copy(extensionStoreCount = count) }
            }
        }
    }

    fun onEvent(event: SettingsEvent) {
        val titleRes = lockPromptTitle(event)

        if (titleRes == null) apply(event) else authenticateThenApply(event, titleRes)
    }

    private fun apply(event: SettingsEvent) {
        val applied = checkShizuku(event)

        if (applied is SettingsEvent.RestoreDefault) {
            restore(applied.key)
        } else if (applied == SettingsEvent.CategoriesRequested) {
            loadCategories()
        } else if (applied == SettingsEvent.DownloadUsageRequested) {
            loadDownloadUsage()
        } else if (applied == SettingsEvent.HistoryClearConfirmed) {
            viewModelScope.launch { history.clear() }
        } else if (applied is SettingsEvent.NovelFontFile) {
            novelFontActions.run(applied)
        } else if (applied is SettingsEvent.ReaderLutFileChosen) {
            change(applied)
            importLut(applied.uri)
        } else if (
            applied == SettingsEvent.MatchPinnedSourcesRequested ||
            applied == SettingsEvent.MatchEnabledSourcesRequested
        ) {
            matchMigrationSources(isPinned = applied == SettingsEvent.MatchPinnedSourcesRequested)
        } else {
            if (applied == SettingsEvent.RevokeTrustConfirmed) trust.revokeAll()
            if (applied == SettingsEvent.SearchOpened) loadSearchedValues()
            change(applied)
        }
    }

    // The row keeps its old value until the prompt passes; a second change while one prompt shows is dropped.
    private fun authenticateThenApply(
        event: SettingsEvent,
        titleRes: Int,
    ) {
        if (authentication?.isActive == true) return

        authentication = viewModelScope.launch { if (authenticator.authenticate(titleRes)) apply(event) }
    }

    private fun change(applied: SettingsEvent) {
        mutableState.update { it.reduce(applied) }
        bindings.persist(applied, mutableState.value)
        mutableState.update { it.copy(modifiedKeys = bindings.modifiedKeys()) }
    }

    private fun checkShizuku(event: SettingsEvent): SettingsEvent =
        if (event == SettingsEvent.ExtensionInstallerChanged(EXTENSION_INSTALLER_SHIZUKU) && !shizuku.isInstalled()) {
            SettingsEvent.ShizukuMissing
        } else {
            event
        }

    // A restored value can change other fields (a theme also resolves its fallback), so the page reloads them all.
    private fun restore(key: String) {
        bindings.restore(key)
        reload()
    }

    // J2K writes the matched list straight into `migrate_sources` and offers Undo; the old list is kept for it.
    private fun matchMigrationSources(isPinned: Boolean) {
        val previous = bindings.storedMigrationSources()
        val sources =
            if (isPinned) {
                bindings.pinnedMigrationSources()
            } else {
                bindings.enabledMigrationSources(catalogueSources.sources())
            }

        change(SettingsEvent.MigrationSourcesMatched(sources = sources, previous = previous))
    }

    // Search shows the values that the other pages load as they open. The size of the downloads is left out: it walks
    // the whole folder, and the row has a summary without it.
    private fun loadSearchedValues() {
        loadCategories()
        novelFontActions.run(SettingsEvent.NovelFontsRequested)
    }

    private fun loadCategories() {
        viewModelScope.launch {
            val loaded = categories.load()

            mutableState.update { current -> current.copy(library = current.library.copy(categories = loaded)) }
        }
    }

    // An unreadable folder leaves the size unknown, and the row falls back to J2K's summary.
    @Suppress("TooGenericExceptionCaught") // The storage may be a SAF tree, which throws what its provider throws.
    private fun loadDownloadUsage() {
        viewModelScope.launch {
            val bytes =
                try {
                    downloadUsage.totalBytes()
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (error: Exception) {
                    logger.log(Level.WARNING, "Cannot size the downloads folder", error)
                    null
                }

            mutableState.update { current -> current.copy(downloads = current.downloads.copy(usedBytes = bytes)) }
        }
    }

    // A file the importer cannot read counts as not a LUT, as in the reader sheet.
    @Suppress("TooGenericExceptionCaught") // The picked document's provider throws what it throws.
    private fun importLut(uri: String) {
        viewModelScope.launch {
            val name =
                try {
                    lutImporter.import(uri)
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (error: Exception) {
                    logger.log(Level.WARNING, "Cannot import the reader LUT", error)
                    null
                }

            change(SettingsEvent.ReaderLutImported(name))
        }
    }

    private fun reload() {
        mutableState.update { current ->
            val loaded = bindings.load()

            loaded.copy(
                library = loaded.library.copy(categories = current.library.categories),
                downloads = loaded.downloads.copy(usedBytes = current.downloads.usedBytes),
                isSearchOpen = current.isSearchOpen,
                searchQuery = current.searchQuery,
                isShizukuDialogVisible = current.isShizukuDialogVisible,
                isRevokeTrustDialogVisible = current.isRevokeTrustDialogVisible,
                appUpdate = loaded.appUpdate.copy(isBetaWarningVisible = current.appUpdate.isBetaWarningVisible),
                dateSampleMillis = current.dateSampleMillis,
                novel =
                    loaded.novel.copy(
                        importedFonts = current.novel.importedFonts,
                        fontStatus = current.novel.fontStatus,
                    ),
                reader = loaded.reader.copy(lutStatus = current.reader.lutStatus),
                browse = loaded.browse.copy(migrationSourcesUndo = current.browse.migrationSourcesUndo),
                extensionStoreCount = current.extensionStoreCount,
            )
        }
    }
}

// The app lock rows and their restore marks ask for the device unlock first, with the row's title on the prompt.
private val LOCK_PROMPT_TITLES =
    mapOf(
        PreferenceKeys.USE_BIOMETRICS to R.string.lock_with_biometrics,
        PreferenceKeys.LOCK_AFTER to R.string.lock_when_idle,
    )

private fun lockPromptTitle(event: SettingsEvent): Int? {
    val key =
        if (event is SettingsEvent.AppLockChanged) {
            PreferenceKeys.USE_BIOMETRICS
        } else if (event is SettingsEvent.LockAfterChanged) {
            PreferenceKeys.LOCK_AFTER
        } else {
            (event as? SettingsEvent.RestoreDefault)?.key
        }

    return LOCK_PROMPT_TITLES[key]
}
