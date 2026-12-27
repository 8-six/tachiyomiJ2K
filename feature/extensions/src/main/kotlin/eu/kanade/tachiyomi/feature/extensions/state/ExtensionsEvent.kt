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

    /** Stops every running update of the updates group. */
    data object CancelUpdates : ExtensionsEvent

    data class Trust(
        val extension: ExtensionInfo,
    ) : ExtensionsEvent

    /** A long press on an extension on the device asks to uninstall it. */
    data class UninstallClicked(
        val extension: ExtensionInfo,
    ) : ExtensionsEvent

    data object UninstallConfirmed : ExtensionsEvent

    data object UninstallDismissed : ExtensionsEvent

    /** Opens or closes [group], which stays so the next time. */
    data class GroupToggled(
        val group: String,
    ) : ExtensionsEvent

    /** Opens or closes the row the updates share. */
    data object UpdatesToggled : ExtensionsEvent

    data object Refreshed : ExtensionsEvent

    data object MessageShown : ExtensionsEvent
}
