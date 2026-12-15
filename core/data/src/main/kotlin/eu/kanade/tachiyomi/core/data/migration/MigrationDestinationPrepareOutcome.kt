package eu.kanade.tachiyomi.core.data.migration

sealed interface MigrationDestinationPrepareOutcome {
    data object Ready : MigrationDestinationPrepareOutcome

    data object Failed : MigrationDestinationPrepareOutcome
}
