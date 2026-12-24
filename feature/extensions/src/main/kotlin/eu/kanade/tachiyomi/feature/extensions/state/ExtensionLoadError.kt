package eu.kanade.tachiyomi.feature.extensions.state

/** Why an installed extension has no sources, in as much as the list says. */
enum class ExtensionLoadError {
    COULD_NOT_LOAD,
    UNSUPPORTED_VERSION,
    NOT_SIGNED,
}
