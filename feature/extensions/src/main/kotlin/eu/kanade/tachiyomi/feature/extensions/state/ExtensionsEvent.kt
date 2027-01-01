package eu.kanade.tachiyomi.feature.extensions.state

/** What the extension list reports to its ViewModel. */
sealed interface ExtensionsEvent {
    data class QueryChanged(
        val query: String,
    ) : ExtensionsEvent

    data class KindPicked(
        val kind: KindFilter,
    ) : ExtensionsEvent

    data object NsfwToggled : ExtensionsEvent

    data class OrderPicked(
        val order: InstalledOrder,
    ) : ExtensionsEvent

    /** Installs an available extension, updates one with an update, or tries a failed install again. */
    data class Install(
        val extension: ExtensionInfo,
    ) : ExtensionsEvent

    /** Stops a running install or update; the row goes back to its action. */
    data class CancelInstall(
        val extension: ExtensionInfo,
    ) : ExtensionsEvent

    data object UpdateAll : ExtensionsEvent

    /** OK on J2K's notice before the first "Update all", which is then not shown again. */
    data object UpdateAllConfirmed : ExtensionsEvent

    data object UpdateAllDismissed : ExtensionsEvent

    /** Stops all that is being installed or updated. */
    data object CancelInstalls : ExtensionsEvent

    data class Trust(
        val extension: ExtensionInfo,
    ) : ExtensionsEvent

    /** Opens the details of an extension on the device. */
    data class DetailsOpened(
        val extension: ExtensionInfo,
    ) : ExtensionsEvent

    data object DetailsClosed : ExtensionsEvent

    /** A change of what the user chose for an installed extension. */
    sealed interface Choice : ExtensionsEvent

    data class SourcesShown(
        val sources: List<ExtensionSourceInfo>,
        val isShown: Boolean,
    ) : Choice

    data class PinToggled(
        val extension: ExtensionInfo,
        val isPinned: Boolean,
    ) : Choice

    data class IncognitoToggled(
        val extension: ExtensionInfo,
        val isIncognito: Boolean,
    ) : Choice

    /** Uninstalls an extension, and asks first when works of the library may lose their source. */
    data class UninstallClicked(
        val extension: ExtensionInfo,
    ) : ExtensionsEvent

    data object UninstallConfirmed : ExtensionsEvent

    data object UninstallDismissed : ExtensionsEvent

    /** Opens or closes the language of [group], which stays so the next time. */
    data class GroupToggled(
        val group: String,
    ) : ExtensionsEvent

    data object Refreshed : ExtensionsEvent

    data object MessageShown : ExtensionsEvent
}
