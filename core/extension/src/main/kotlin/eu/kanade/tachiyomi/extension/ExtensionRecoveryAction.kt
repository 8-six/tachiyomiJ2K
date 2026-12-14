package eu.kanade.tachiyomi.extension

enum class ExtensionRecoveryAction {
    /** The previous private copy loads again. The failing copy is kept aside for diagnosis. */
    KeepPreviousVersion,

    /** The extension stays installed but unloaded, and the user sees the reason. */
    MarkError,

    /** The package is damaged. The user installs it again. */
    RequestReinstall,

    /** Not an error: the user's own setting hides the extension. */
    Ignore,
}
