package eu.kanade.tachiyomi.extension

/** J2K's installer choice; [value] is what the `extension_installer` preference stores. */
enum class ExtensionInstallerMode(
    val value: Int,
) {
    PACKAGE_INSTALLER(0),
    SHIZUKU(1),
    PRIVATE(2),
    ;

    companion object {
        // J2K installs with the package installer for any value it does not know.
        fun fromValue(value: Int): ExtensionInstallerMode =
            entries.firstOrNull { it.value == value } ?: PACKAGE_INSTALLER
    }
}
