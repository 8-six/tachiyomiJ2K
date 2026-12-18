package eu.kanade.tachiyomi.feature.settings.state

import kotlinx.coroutines.flow.MutableStateFlow

/** Records what the page asked to back up or restore. */
internal class FakeBackupRunner : SettingsBackupRunner {
    override val status = MutableStateFlow<SettingsBackupStatus>(SettingsBackupStatus.Idle)
    val created = mutableListOf<Pair<String, Int>>()
    val restored = mutableListOf<Pair<String, Int>>()

    override fun fileName(): String = "eu.kanade.tachiyomi_2026-12-18_10-30.tachibk"

    override fun create(
        uri: String,
        flags: Int,
    ) {
        created += uri to flags
    }

    override fun restore(
        uri: String,
        flags: Int,
    ) {
        restored += uri to flags
    }

    override fun clearResult() {
        status.value = SettingsBackupStatus.Idle
    }
}
