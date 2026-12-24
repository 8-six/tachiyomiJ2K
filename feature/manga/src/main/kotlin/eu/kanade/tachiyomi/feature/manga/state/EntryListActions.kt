package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.data.WorkChapterSettings
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.chapter.ChapterFilterFlags
import eu.kanade.tachiyomi.domain.chapter.ChapterFlags
import eu.kanade.tachiyomi.domain.chapter.ChapterListSettings
import eu.kanade.tachiyomi.domain.chapter.ScanlatorEdit
import eu.kanade.tachiyomi.domain.chapter.edited
import eu.kanade.tachiyomi.domain.library.LibrarySmartMerge

/** J2K's chapter sort, filter and scanlator sheets: per-work choices, or the global defaults with "Set as default". */
internal class EntryListActions(
    private val key: WorkKey,
    private val settings: WorkChapterSettings,
    private val preferences: Preferences,
) {
    suspend fun run(
        event: EntryListEvent,
        source: EntrySource,
    ) {
        val flags = source.chapterFlags
        val defaults = source.defaults
        val shown = ChapterFlags.settings(flags = flags, defaults = defaults)

        when (event) {
            is EntryListEvent.SortChanged -> {
                save(
                    ChapterFlags.withSort(
                        flags = flags,
                        sort = event.sort,
                        isDescending = event.isDescending,
                        defaults = defaults,
                    ),
                )
            }

            is EntryListEvent.FilterChanged -> {
                val filters = shown.with(event)

                save(
                    ChapterFlags.withFilters(
                        flags = flags,
                        unread = filters.unread,
                        downloaded = filters.downloaded,
                        bookmarked = filters.bookmarked,
                        defaults = defaults,
                    ),
                )
            }

            is EntryListEvent.TitlesHidden -> {
                save(ChapterFlags.withTitleHidden(flags = flags, isHidden = event.isHidden, defaults = defaults))
            }

            EntryListEvent.SortSetAsDefault -> {
                preferences.sortChapterOrder().set(shown.sort.flag)
                preferences.chaptersDescAsDefault().set(shown.isDescending)
                save(ChapterFlags.withGlobalSort(flags))
            }

            EntryListEvent.FiltersSetAsDefault -> {
                preferences.filterChapterByRead().set(ChapterFilterFlags.unreadFlag(shown.unread))
                preferences.filterChapterByDownloaded().set(ChapterFilterFlags.downloadedFlag(shown.downloaded))
                preferences.filterChapterByBookmarked().set(ChapterFilterFlags.bookmarkedFlag(shown.bookmarked))
                preferences.hideChapterTitlesByDefault().set(shown.isTitleHidden)
                save(ChapterFlags.withGlobalFilters(flags))
            }

            EntryListEvent.SortReset -> {
                save(ChapterFlags.withGlobalSort(flags))
            }

            EntryListEvent.FiltersReset -> {
                save(ChapterFlags.withGlobalFilters(flags))
            }

            is EntryListEvent.HiddenShown -> {
                preferences.showHiddenChapters().set(event.isShown)
            }

            is EntryListEvent.ReadButtonMoved -> {
                preferences.readButtonSide().set(event.side.ordinal)
            }

            is EntryListEvent.ScanlatorsSaved -> {
                saveScanlators(source = source, edit = event.edit)
            }
        }
    }

    private suspend fun saveScanlators(
        source: EntrySource,
        edit: ScanlatorEdit,
    ) {
        val names =
            source.entry.chapters
                .flatMap { chapter -> LibrarySmartMerge.scanlators(chapter.scanlator) }
                .toSet()

        settings.setScanlators(key = key, settings = source.scanlators.edited(edit = edit, all = names))
    }

    private suspend fun save(flags: Int) {
        settings.setChapterFlags(key = key, flags = flags)
    }

    private fun ChapterListSettings.with(event: EntryListEvent.FilterChanged): ChapterListSettings =
        when (event.filter) {
            EntryChapterFilter.UNREAD -> copy(unread = event.state)
            EntryChapterFilter.DOWNLOADED -> copy(downloaded = event.state)
            EntryChapterFilter.BOOKMARKED -> copy(bookmarked = event.state)
        }
}
