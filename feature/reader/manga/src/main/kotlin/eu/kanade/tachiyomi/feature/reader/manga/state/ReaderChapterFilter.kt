package eu.kanade.tachiyomi.feature.reader.manga.state

import eu.kanade.tachiyomi.core.data.WorkMetadata
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.chapter.ChapterFilterFlags
import eu.kanade.tachiyomi.domain.chapter.ChapterFlags
import eu.kanade.tachiyomi.domain.chapter.ChapterListSettings
import eu.kanade.tachiyomi.domain.chapter.ChapterListing
import eu.kanade.tachiyomi.domain.chapter.ChapterSortOrder
import eu.kanade.tachiyomi.domain.chapter.ChapterTriState
import eu.kanade.tachiyomi.domain.chapter.ScanlatorSettings

/**
 * The chapters the reader moves between, as J2K picks them: never a hidden chapter, a hidden scanlator's or a smart
 * merge duplicate, and with `skip_filtered` also none the entry's read, download and bookmark filters hide.
 */
@Suppress("LongParameterList") // What the list reads, and whether its filters count.
internal suspend fun chaptersShownInList(
    chapters: List<Chapter>,
    metadata: WorkMetadata?,
    defaults: ChapterListSettings,
    isSmartMergeGlobal: Boolean,
    isDownloaded: suspend (Chapter) -> Boolean,
    isFilterSkipped: Boolean = true,
): List<Chapter> {
    // Without `skip_filtered` only the list's three filters are ignored: J2K never opens a hidden chapter or group.
    val settings =
        if (isFilterSkipped) {
            ChapterFlags.settings(flags = metadata?.chapterFlags ?: 0, defaults = defaults)
        } else {
            ChapterListSettings()
        }

    // Only a download filter needs to know which chapters are saved.
    val saved =
        if (settings.downloaded == ChapterTriState.ANY) {
            emptySet()
        } else {
            chapters
                .filter { chapter -> isDownloaded(chapter) }
                .mapTo(mutableSetOf()) { chapter -> chapter.path }
        }

    val shown =
        ChapterListing.visible(
            chapters = chapters,
            settings = settings,
            scanlators =
                metadata?.let { stored ->
                    ScanlatorSettings.fromStored(
                        hidden = stored.filteredScanlators,
                        priority = stored.scanlatorPriority,
                        mergeMode = stored.smartMergeMode,
                    )
                } ?: ScanlatorSettings(),
            isSmartMergeGlobal = isSmartMergeGlobal,
            isDownloaded = { chapter -> chapter.path in saved },
        )

    return shown
}

// The global defaults of J2K's chapter sheet, the same the entry screen starts from.
internal fun Preferences.chapterDefaults(): ChapterListSettings =
    ChapterListSettings(
        sort = ChapterSortOrder.fromFlag(sortChapterOrder().get()),
        isDescending = chaptersDescAsDefault().get(),
        unread = ChapterFilterFlags.unread(filterChapterByRead().get()),
        downloaded = ChapterFilterFlags.downloaded(filterChapterByDownloaded().get()),
        bookmarked = ChapterFilterFlags.bookmarked(filterChapterByBookmarked().get()),
        isTitleHidden = hideChapterTitlesByDefault().get(),
    )

/** The chapters the entry's list shows, plus the one at [keep], which is the chapter being opened. */
internal suspend fun List<Chapter>.shownOnly(
    metadata: WorkMetadata?,
    preferences: Preferences,
    keep: String,
    isFilterSkipped: Boolean,
    isDownloaded: suspend (Chapter) -> Boolean,
): List<Chapter> {
    val shown =
        chaptersShownInList(
            chapters = this,
            metadata = metadata,
            defaults = preferences.chapterDefaults(),
            isSmartMergeGlobal = preferences.smartScanlatorMerge().get(),
            isDownloaded = isDownloaded,
            isFilterSkipped = isFilterSkipped,
        ).mapTo(mutableSetOf()) { chapter -> chapter.path }

    return filter { chapter -> chapter.path in shown || chapter.path == keep }
}
