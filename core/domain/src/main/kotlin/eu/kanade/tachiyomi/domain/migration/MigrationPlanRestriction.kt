package eu.kanade.tachiyomi.domain.migration

/**
 * Drops what the pre-migration boxes leave out. Matching still runs on every chapter, so history and downloads map
 * even when the chapter state stays behind.
 */
fun MigrationPlan.restrictedTo(flags: MigrationFlags): MigrationPlan =
    copy(
        chapters = chapters.keptIf(flags.hasChapters),
        history = history.keptIf(flags.hasHistory),
        categories = categories.keptIf(flags.hasCategories),
        tracking = tracking.keptIf(flags.hasTracking),
        downloads = downloads.keptIf(flags.hasDownloads),
        unmatched =
            unmatched.copy(
                history = unmatched.history.keptIf(flags.hasHistory),
                downloads = unmatched.downloads.keptIf(flags.hasDownloads),
            ),
        conflicts = conflicts.filter { conflict -> isConflictKept(conflict = conflict, flags = flags) },
        customInfo = customInfo.takeIf { flags.hasCustomInfo },
        hasCustomCover = flags.hasCustomInfo && hasCustomCover,
    )

private fun <T> List<T>.keptIf(isKept: Boolean): List<T> = if (isKept) this else emptyList()

private fun isConflictKept(
    conflict: MigrationConflict,
    flags: MigrationFlags,
): Boolean =
    when (conflict) {
        is MigrationConflict.ExistingChapterState -> flags.hasChapters

        is MigrationConflict.ExistingHistory -> flags.hasHistory

        is MigrationConflict.DuplicateChapterNumber,
        is MigrationConflict.DuplicateChapterTitle,
        is MigrationConflict.DuplicateSourceChapterNumber,
        -> true
    }
