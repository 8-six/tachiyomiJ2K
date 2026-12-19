package eu.kanade.tachiyomi.feature.extensions.state

/** Where an extension stands on this device, as J2K's extension list sorts it. */
enum class ExtensionState {
    AVAILABLE,
    INSTALLED,
    HAS_UPDATE,

    /** Installed, but no repository offers it any more. */
    OBSOLETE,

    /** Installed with a signature the user has not trusted yet, so it is not loaded. */
    UNTRUSTED,
}
