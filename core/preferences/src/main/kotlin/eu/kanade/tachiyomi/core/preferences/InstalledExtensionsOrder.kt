package eu.kanade.tachiyomi.core.preferences

private const val LANGUAGE_ORDER = 3

enum class InstalledExtensionsOrder(
    val value: Int,
) {
    Name(0),
    RecentlyUpdated(1),
    RecentlyInstalled(2),
    Language(LANGUAGE_ORDER),
    ;

    companion object {
        fun fromValue(value: Int): InstalledExtensionsOrder = entries.firstOrNull { it.value == value } ?: Name
    }
}
