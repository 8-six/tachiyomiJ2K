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
 * J2K's `skip_filtered`: the chapters the entry's own list shows (its read, download and bookmark filters and its
 * hidden scanlators), so the next and previous chapter never land on one the list hides.
 */
internal suspend fun chaptersShownInList(
    chapters: List<Chapter>,
    metadata: WorkMetadata?,
    defaults: ChapterListSettings,
    isSmartMergeGlobal: Boolean,
    isDownloaded: suspend (Chapter) -> Boolean,
): List<Chapter> {
    val settings = ChapterFlags.settings(flags = metadata?.chapterFlags ?: 0, defaults = defaults)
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
    isDownloaded: suspend (Chapter) -> Boolean,
): List<Chapter> {
    val shown =
        chaptersShownInList(
            chapters = this,
            metadata = metadata,
            defaults = preferences.chapterDefaults(),
            isSmartMergeGlobal = preferences.smartScanlatorMerge().get(),
            isDownloaded = isDownloaded,
        ).mapTo(mutableSetOf()) { chapter -> chapter.path }

    return filter { chapter -> chapter.path in shown || chapter.path == keep }
}
