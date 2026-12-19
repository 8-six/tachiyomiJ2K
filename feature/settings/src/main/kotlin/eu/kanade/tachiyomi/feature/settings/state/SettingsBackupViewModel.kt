package eu.kanade.tachiyomi.feature.settings.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * J2K's Create backup, Restore backup and Export database: the option dialogs here, the jobs in
 * [SettingsBackupRunner] and [SettingsDatabaseExporter].
 */
@Inject
class SettingsBackupViewModel(
    private val runner: SettingsBackupRunner,
    private val exporter: SettingsDatabaseExporter,
) : ViewModel() {
    private val dialogs = MutableStateFlow(SettingsBackupUiState())

    // The flags of the confirmed create dialog, kept while the system file creator is open.
    private var pendingFlags: Int? = null

    val state: StateFlow<SettingsBackupUiState> =
        combine(dialogs, runner.status, exporter.status) { current, status, export ->
            current.copy(status = status, export = export)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = dialogs.value.copy(status = runner.status.value, export = exporter.status.value),
        )

    /** The name the file creator suggests. */
    fun fileName(): String = runner.fileName()

    /** The name the file creator suggests for the database export. */
    fun databaseFileName(): String = exporter.fileName()

    fun onAction(action: SettingsBackupAction) {
        when (action) {
            SettingsBackupAction.CreateRequested -> {
                ifIdle { dialogs.update { it.copy(createOptions = SettingsBackupOption.defaults) } }
            }

            is SettingsBackupAction.CreateOptionChanged -> {
                changeCreateOption(action)
            }

            SettingsBackupAction.CreateConfirmed -> {
                pendingFlags = dialogs.value.createOptions?.toBackupFlags()
                dialogs.update { it.copy(createOptions = null) }
            }

            is SettingsBackupAction.CreateDocumentChosen -> {
                createIn(action.uri)
            }

            SettingsBackupAction.RestoreRequested -> {
                ifIdle {}
            }

            is SettingsBackupAction.RestoreFileChosen -> {
                action.uri?.let(::check)
            }

            is SettingsBackupAction.RestoreOptionChanged -> {
                changeRestoreOption(action)
            }

            SettingsBackupAction.RestoreConfirmed -> {
                restore()
            }

            SettingsBackupAction.DialogDismissed -> {
                pendingFlags = null
                dialogs.update { it.copy(createOptions = null, restoreUri = null, rejectedRestore = null) }
            }

            SettingsBackupAction.ResultDismissed -> {
                runner.clearResult()
            }

            SettingsBackupAction.BusyMessageShown -> {
                dialogs.update { it.copy(isBusyMessageVisible = false, isExportBusyMessageVisible = false) }
            }

            is SettingsBackupAction.Export -> {
                onExportAction(action)
            }
        }
    }

    private fun onExportAction(action: SettingsBackupAction.Export) {
        when (action) {
            SettingsBackupAction.ExportRequested -> {
                if (exporter.status.value == SettingsExportStatus.Exporting) {
                    dialogs.update { it.copy(isExportBusyMessageVisible = true) }
                }
            }

            is SettingsBackupAction.ExportDocumentChosen -> {
                action.uri?.let(exporter::export)
            }

            SettingsBackupAction.ExportResultShown -> {
                exporter.clearResult()
            }
        }
    }

    private fun changeCreateOption(action: SettingsBackupAction.CreateOptionChanged) {
        // J2K keeps library entries ticked: a backup without them restores nothing.
        if (action.option == SettingsBackupOption.LIBRARY_ENTRIES) return

        dialogs.update { current ->
            val options = current.createOptions

            when {
                options == null -> current
                action.isChecked -> current.copy(createOptions = options + action.option)
                else -> current.copy(createOptions = options - action.option)
            }
        }
    }

    private fun changeRestoreOption(action: SettingsBackupAction.RestoreOptionChanged) {
        dialogs.update { current ->
            val options = current.restoreOptions

            current.copy(restoreOptions = if (action.isChecked) options + action.option else options - action.option)
        }
    }

    // J2K reads the file before its restore dialog, to list what is missing or to refuse it.
    private fun check(uri: String) {
        viewModelScope.launch {
            when (val result = runner.check(uri)) {
                is SettingsRestoreCheck.Ready -> {
                    dialogs.update { current ->
                        current.copy(
                            restoreUri = uri,
                            restoreOptions = SettingsRestoreOption.entries.toSet(),
                            restoreCheck = result.check,
                        )
                    }
                }

                SettingsRestoreCheck.Empty,
                is SettingsRestoreCheck.Invalid,
                -> {
                    dialogs.update { it.copy(rejectedRestore = result) }
                }
            }
        }
    }

    private fun createIn(uri: String?) {
        val flags = pendingFlags

        pendingFlags = null

        if (uri != null && flags != null) runner.create(uri = uri, flags = flags)
    }

    private fun restore() {
        val current = dialogs.value
        val uri = current.restoreUri
        val flags = current.restoreOptions.toRestoreFlags()

        dialogs.update { it.copy(restoreUri = null) }

        if (uri != null && flags != 0) runner.restore(uri = uri, flags = flags)
    }

    private inline fun ifIdle(start: () -> Unit) {
        if (runner.status.value.isRunning) {
            dialogs.update { it.copy(isBusyMessageVisible = true) }
        } else {
            start()
        }
    }
}
