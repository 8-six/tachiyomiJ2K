package eu.kanade.tachiyomi.feature.migration.state

sealed interface MigrationOptionsEvent {
    data class FlagToggled(
        val flag: MigrationFlag,
    ) : MigrationOptionsEvent

    data class SourceToggled(
        val id: Long,
    ) : MigrationOptionsEvent

    data class MostChaptersSelected(
        val isMostChapters: Boolean,
    ) : MigrationOptionsEvent

    data class SkipPreMigrationToggled(
        val isSkipped: Boolean,
    ) : MigrationOptionsEvent
}
