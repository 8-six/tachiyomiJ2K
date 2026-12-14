package eu.kanade.tachiyomi.extension

sealed interface ExtensionLoadResult {
    val pkgName: String

    data class Loaded(
        val extension: LoadedExtension,
    ) : ExtensionLoadResult {
        override val pkgName: String get() = extension.pkgName
    }

    /** No class of the extension was loaded. The user can trust [extension] and load it again. */
    data class Untrusted(
        val extension: UntrustedExtension,
    ) : ExtensionLoadResult {
        override val pkgName: String get() = extension.pkgName
    }

    data class Failed(
        override val pkgName: String,
        val failure: LoadFailure,
    ) : ExtensionLoadResult
}
