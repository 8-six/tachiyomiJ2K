package eu.kanade.tachiyomi.feature.settings.state

sealed interface ClearDatabaseEvent {
    data class Toggle(
        val sourceId: Long,
    ) : ClearDatabaseEvent

    data object SelectAll : ClearDatabaseEvent

    data object SelectInverse : ClearDatabaseEvent

    data object SelectUninstalled : ClearDatabaseEvent

    data class Sort(
        val sort: ClearDatabaseSort,
    ) : ClearDatabaseEvent

    data object ClearRequested : ClearDatabaseEvent

    data class KeepReadChanged(
        val isKeepingRead: Boolean,
    ) : ClearDatabaseEvent

    data object ClearConfirmed : ClearDatabaseEvent

    data object ClearDismissed : ClearDatabaseEvent

    data object CompletedShown : ClearDatabaseEvent
}
