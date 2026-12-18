package eu.kanade.tachiyomi.feature.settings.state

import eu.kanade.tachiyomi.core.preferences.Preference
import eu.kanade.tachiyomi.core.preferences.Preferences

/** The preferences of the automatic backups. The app schedules the backup job from the interval. */
internal class SettingsBackupBindings(
    private val preferences: Preferences,
) {
    private val choices: Map<SettingsBackupChoice, Preference<Int>> =
        mapOf(
            SettingsBackupChoice.INTERVAL to preferences.backupInterval(),
            SettingsBackupChoice.SLOTS to preferences.numberOfBackups(),
        )

    // The folder is an action row (it has no default to restore), so it is watched, not bound.
    val bound: List<Preference<*>> = choices.values.toList()

    val watched: List<Preference<*>> = listOf(preferences.backupsDirectory())

    fun load(): SettingsBackupState {
        val stored = preferences.backupsDirectory().get()

        return SettingsBackupState(
            choices = choices.mapValues { (_, preference) -> preference.get() },
            location = readableLocation(stored),
            isFileLocation = !isTreeLocation(stored),
        )
    }

    fun persist(event: SettingsEvent.Backup) {
        when (event) {
            is SettingsEvent.BackupChoiceChanged -> choices.getValue(event.choice).set(event.value)
            is SettingsEvent.BackupLocationChanged -> preferences.backupsDirectory().set(event.uri)
        }
    }
}
