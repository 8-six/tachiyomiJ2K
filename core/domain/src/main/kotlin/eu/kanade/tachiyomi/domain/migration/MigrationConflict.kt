package eu.kanade.tachiyomi.domain.migration

sealed interface MigrationConflict {
    data class DuplicateChapterNumber(
        val number: MigrationChapterNumber,
        val destinationPaths: List<String>,
    ) : MigrationConflict

    data class DuplicateChapterTitle(
        val normalizedTitle: String,
        val destinationPaths: List<String>,
    ) : MigrationConflict

    data class DuplicateSourceChapterNumber(
        val number: MigrationChapterNumber,
        val sourcePaths: List<String>,
    ) : MigrationConflict

    data class ExistingChapterState(
        val sourcePaths: List<String>,
        val destinationPath: String,
        val isSourceRead: Boolean,
        val isDestinationRead: Boolean,
        val isSourceBookmarked: Boolean,
        val isDestinationBookmarked: Boolean,
        val sourcePosition: Long,
        val destinationPosition: Long,
    ) : MigrationConflict

    data class ExistingHistory(
        val destinationPath: String,
        val sourceLastRead: Long,
        val destinationLastRead: Long,
        val sourceReadDuration: Long,
        val destinationReadDuration: Long,
    ) : MigrationConflict
}
