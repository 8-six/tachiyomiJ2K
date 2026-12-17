package eu.kanade.tachiyomi.feature.extensions.state

sealed interface ExtensionDetailsEvent {
    data object UninstallClicked : ExtensionDetailsEvent

    data object UninstallConfirmed : ExtensionDetailsEvent

    data object UninstallDismissed : ExtensionDetailsEvent

    data object AppInfoClicked : ExtensionDetailsEvent

    data object UpdateClicked : ExtensionDetailsEvent

    data object TrustClicked : ExtensionDetailsEvent

    data class SourceToggled(
        val sourceId: Long,
        val isEnabled: Boolean,
    ) : ExtensionDetailsEvent

    data object MessageShown : ExtensionDetailsEvent
}
