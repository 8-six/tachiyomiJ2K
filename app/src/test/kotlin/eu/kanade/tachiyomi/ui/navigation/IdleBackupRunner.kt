package eu.kanade.tachiyomi.ui.navigation

import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupRunner
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupStatus
import eu.kanade.tachiyomi.feature.settings.state.SettingsRestoreCheck
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** A backup runner for screens that only show the settings: it never runs a job. */
class IdleBackupRunner : SettingsBackupRunner {
    override val status: StateFlow<SettingsBackupStatus> = MutableStateFlow(SettingsBackupStatus.Idle)

    override fun fileName(): String = "eu.kanade.tachiyomi_2026-12-18_10-30.tachibk"

    override fun create(
        uri: String,
        flags: Int,
    ) = Unit

    override suspend fun check(uri: String): SettingsRestoreCheck = SettingsRestoreCheck.Invalid(message = "")

    override fun restore(
        uri: String,
        flags: Int,
    ) = Unit

    override fun clearResult() = Unit
}
