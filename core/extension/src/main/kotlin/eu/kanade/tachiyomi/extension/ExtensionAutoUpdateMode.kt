package eu.kanade.tachiyomi.extension

/** J2K's `auto_update_extensions`; [value] is what the preference stores. */
enum class ExtensionAutoUpdateMode(
    val value: Int,
) {
    ANY_NETWORK(0),
    UNMETERED_ONLY(1),
    NEVER(2),
    ;

    companion object {
        // J2K installs over any network only for 0 and never only for 2, so any other value waits for Wi-Fi.
        fun fromValue(value: Int): ExtensionAutoUpdateMode =
            entries.firstOrNull { mode -> mode.value == value } ?: UNMETERED_ONLY
    }
}
