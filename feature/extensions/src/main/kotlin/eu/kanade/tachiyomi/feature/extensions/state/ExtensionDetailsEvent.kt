package eu.kanade.tachiyomi.feature.extensions.state

sealed interface ExtensionDetailsEvent {
    data object UninstallClicked : ExtensionDetailsEvent

    data object UninstallConfirmed : ExtensionDetailsEvent

    data object UninstallDismissed : ExtensionDetailsEvent

    data object AppInfoClicked : ExtensionDetailsEvent

    data object UpdateClicked : ExtensionDetailsEvent

    data object UpdateCancelled : ExtensionDetailsEvent

    data object TrustClicked : ExtensionDetailsEvent

    data object EnableAllClicked : ExtensionDetailsEvent

    data object DisableAllClicked : ExtensionDetailsEvent

    data object ClearCookiesClicked : ExtensionDetailsEvent

    data object OpenRepoClicked : ExtensionDetailsEvent

    /** J2K's per-extension incognito: reading from the extension's sources records no history. */
    data class IncognitoToggled(
        val isEnabled: Boolean,
    ) : ExtensionDetailsEvent

    data class SourceToggled(
        val sourceId: Long,
        val isEnabled: Boolean,
    ) : ExtensionDetailsEvent

    data object MessageShown : ExtensionDetailsEvent
}
