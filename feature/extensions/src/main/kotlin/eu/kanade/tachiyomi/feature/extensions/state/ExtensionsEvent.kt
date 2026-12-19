package eu.kanade.tachiyomi.feature.extensions.state

/** What the extension list reports to its ViewModel. */
sealed interface ExtensionsEvent {
    data class QueryChanged(
        val query: String,
    ) : ExtensionsEvent

    data class KindPicked(
        val kind: KindFilter,
    ) : ExtensionsEvent

    data class OrderPicked(
        val order: InstalledOrder,
    ) : ExtensionsEvent

    /** Installs an available extension, updates one with an update, or tries a failed install again. */
    data class Install(
        val extension: ExtensionInfo,
    ) : ExtensionsEvent

    data object UpdateAll : ExtensionsEvent

    data class Trust(
        val extension: ExtensionInfo,
    ) : ExtensionsEvent

    data object Refreshed : ExtensionsEvent

    data object MessageShown : ExtensionsEvent
}
