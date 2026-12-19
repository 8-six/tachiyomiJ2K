package eu.kanade.tachiyomi.feature.extensions.state

private const val NAME_VALUE = 0
private const val RECENTLY_UPDATED_VALUE = 1
private const val RECENTLY_INSTALLED_VALUE = 2
private const val LANGUAGE_VALUE = 3

/** J2K's `InstalledExtensionsOrder`, stored as [value] under `installed_extensions_order`. */
enum class InstalledOrder(
    val value: Int,
) {
    NAME(NAME_VALUE),
    RECENTLY_UPDATED(RECENTLY_UPDATED_VALUE),
    RECENTLY_INSTALLED(RECENTLY_INSTALLED_VALUE),
    LANGUAGE(LANGUAGE_VALUE),
    ;

    companion object {
        fun fromStored(value: Int): InstalledOrder = entries.firstOrNull { order -> order.value == value } ?: NAME
    }
}
