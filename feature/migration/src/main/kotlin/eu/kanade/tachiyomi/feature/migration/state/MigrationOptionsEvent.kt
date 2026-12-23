package eu.kanade.tachiyomi.feature.migration.state

sealed interface MigrationOptionsEvent {
    data class FlagToggled(
        val flag: MigrationFlag,
    ) : MigrationOptionsEvent

    data class SourceToggled(
        val id: Long,
    ) : MigrationOptionsEvent

    data class SourcesMatched(
        val match: MigrationSourceMatch,
    ) : MigrationOptionsEvent

    data class ExtraSearchChanged(
        val text: String,
    ) : MigrationOptionsEvent

    data class MostChaptersSelected(
        val isMostChapters: Boolean,
    ) : MigrationOptionsEvent

    data class SkipPreMigrationToggled(
        val isSkipped: Boolean,
    ) : MigrationOptionsEvent
}
