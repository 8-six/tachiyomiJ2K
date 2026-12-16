package eu.kanade.tachiyomi.core.preferences

const val MANGA_NON_COMPLETED = "manga_ongoing"
const val MANGA_HAS_UNREAD = "manga_fully_read"
const val MANGA_NON_READ = "manga_started"

const val MARK_DUPLICATE_CHAPTER_READ_NEW = "new"
const val MARK_DUPLICATE_CHAPTER_READ_EXISTING = "existing"

const val DEVICE_ONLY_ON_WIFI = "wifi"
const val DEVICE_CHARGING = "ac"
const val DEVICE_BATTERY_NOT_LOW = "battery_not_low"

private const val HIDE_THRESHOLD_HIGHEST = 5
private const val HIDE_THRESHOLD_HIGH = 13
private const val HIDE_THRESHOLD_LOW = 31
private const val HIDE_THRESHOLD_LOWEST = 47

object PreferenceValues {
    const val NOVELS_TAB_AUTO = 0
    const val NOVELS_TAB_ALWAYS = 1
    const val NOVELS_TAB_NEVER = 2

    const val RECENTS_TYPE_ALL = 0
    const val RECENTS_TYPE_MANGA = 1
    const val RECENTS_TYPE_NOVEL = 2

    enum class SecureScreenMode {
        ALWAYS,
        INCOGNITO,
        NEVER,
    }

    enum class SideNavMode(
        val prefValue: Int,
    ) {
        DEFAULT(0),
        NEVER(1),
        ALWAYS(2),
        ;

        companion object {
            fun fromValue(value: Int): SideNavMode = entries.firstOrNull { it.prefValue == value } ?: DEFAULT
        }
    }

    enum class ReaderHideThreshold(
        val threshold: Int,
    ) {
        HIGHEST(threshold = HIDE_THRESHOLD_HIGHEST),
        HIGH(threshold = HIDE_THRESHOLD_HIGH),
        LOW(threshold = HIDE_THRESHOLD_LOW),
        LOWEST(threshold = HIDE_THRESHOLD_LOWEST),
    }

    enum class MigrationSourceOrder(
        val value: Int,
    ) {
        Alphabetically(0),
        MostEntries(1),
        Obsolete(2),
        ;

        companion object {
            fun fromValue(value: Int): MigrationSourceOrder =
                entries.firstOrNull { it.value == value } ?: Alphabetically
        }
    }
}
