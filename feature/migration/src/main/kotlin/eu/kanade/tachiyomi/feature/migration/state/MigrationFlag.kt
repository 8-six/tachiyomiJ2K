package eu.kanade.tachiyomi.feature.migration.state

import eu.kanade.tachiyomi.domain.migration.MigrationFlags

/** One box of J2K's "Data to include in migration", in J2K's order with Tachi's two boxes after them. */
enum class MigrationFlag {
    CHAPTERS,
    HISTORY,
    CATEGORIES,
    TRACKING,
    CUSTOM_INFO,
    DOWNLOADS,
    ;

    fun isOn(flags: MigrationFlags): Boolean =
        when (this) {
            CHAPTERS -> flags.hasChapters
            HISTORY -> flags.hasHistory
            CATEGORIES -> flags.hasCategories
            TRACKING -> flags.hasTracking
            CUSTOM_INFO -> flags.hasCustomInfo
            DOWNLOADS -> flags.hasDownloads
        }

    fun toggle(flags: MigrationFlags): MigrationFlags =
        when (this) {
            CHAPTERS -> flags.copy(hasChapters = !flags.hasChapters)
            HISTORY -> flags.copy(hasHistory = !flags.hasHistory)
            CATEGORIES -> flags.copy(hasCategories = !flags.hasCategories)
            TRACKING -> flags.copy(hasTracking = !flags.hasTracking)
            CUSTOM_INFO -> flags.copy(hasCustomInfo = !flags.hasCustomInfo)
            DOWNLOADS -> flags.copy(hasDownloads = !flags.hasDownloads)
        }
}
