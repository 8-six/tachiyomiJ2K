package eu.kanade.tachiyomi.feature.settings.state

// J2K's automatic backup intervals in hours; 0 manual only.
private val BACKUP_INTERVAL_HOURS = listOf(0, 6, 12, 24, 48, 168)

/** The list rows of the automatic backups, with the values J2K stores, in its order, and J2K's default. */
enum class SettingsBackupChoice(
    val item: SettingsItem,
    val values: List<Int>,
    val default: Int,
) {
    /** Hours between automatic backups; 0 manual only. */
    INTERVAL(SettingsBackupItems.interval, values = BACKUP_INTERVAL_HOURS, default = 0),

    /** How many automatic backups to keep. */
    SLOTS(SettingsBackupItems.slots, values = (1..5).toList(), default = 2),
}
