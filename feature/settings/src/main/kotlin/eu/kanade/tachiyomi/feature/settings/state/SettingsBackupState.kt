package eu.kanade.tachiyomi.feature.settings.state

import androidx.compose.runtime.Immutable

/** The automatic backup rows. `SettingsBackupState()` holds J2K's defaults. */
@Immutable
data class SettingsBackupState(
    val choices: Map<SettingsBackupChoice, Int> =
        SettingsBackupChoice.entries.associateWith { choice -> choice.default },
    /** The stored folder as the user reads it, such as `primary:TachiyomiJ2K/backup`. */
    val location: String = "",
    /**
     * The location is J2K's default file path, not a picked folder: Android 11+ scoped storage may refuse it, and the
     * app then writes automatic backups to its own folder.
     */
    val isFileLocation: Boolean = false,
)

fun SettingsBackupState.value(choice: SettingsBackupChoice): Int = choices[choice] ?: choice.default

/** J2K hides the location and the number of backups while backups are manual. */
val SettingsBackupState.isAutomatic: Boolean
    get() = value(SettingsBackupChoice.INTERVAL) > 0

internal fun SettingsBackupState.reduce(event: SettingsEvent.Backup): SettingsBackupState =
    when (event) {
        is SettingsEvent.BackupChoiceChanged -> {
            copy(choices = choices + (event.choice to event.value))
        }

        is SettingsEvent.BackupLocationChanged -> {
            copy(location = readableLocation(event.uri), isFileLocation = !isTreeLocation(event.uri))
        }
    }
