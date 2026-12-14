package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.domain.library.FilterState
import eu.kanade.tachiyomi.domain.library.LibraryBadgeSettings
import eu.kanade.tachiyomi.domain.library.LibraryFilter
import eu.kanade.tachiyomi.domain.library.LibraryGrouping
import eu.kanade.tachiyomi.domain.library.LibraryPreferences
import eu.kanade.tachiyomi.domain.library.LibrarySort
import eu.kanade.tachiyomi.domain.library.LibrarySorting
import eu.kanade.tachiyomi.domain.library.SeriesType
import eu.kanade.tachiyomi.domain.library.UnreadBadgeMode
import eu.kanade.tachiyomi.domain.library.UnreadFilter

class StoredLibraryPreferences(
    private val storage: KeyValueStorage,
) : LibraryPreferences {
    override val filter: LibraryFilter
        get() = decodeFilter(storage.getString(KEY_FILTER))

    override val sorting: LibrarySorting
        get() = decodeSorting(storage.getString(KEY_SORTING))

    override val grouping: LibraryGrouping
        get() = enumOrNull<LibraryGrouping>(storage.getString(KEY_GROUPING)) ?: LibraryGrouping.CATEGORY

    override val badgeSettings: LibraryBadgeSettings
        get() = decodeBadges(storage.getString(KEY_BADGES))

    override fun updateFilter(filter: LibraryFilter) {
        storage.putString(
            key = KEY_FILTER,
            value =
                encodeFields(
                    "mediaKind" to filter.mediaKind?.name.orEmpty(),
                    "unread" to filter.unread.name,
                    "downloaded" to filter.downloaded.name,
                    "completed" to filter.completed.name,
                    "tracked" to filter.tracked.name,
                    "bookmarked" to filter.bookmarked.name,
                    "seriesType" to filter.seriesType?.name.orEmpty(),
                    "trackerId" to filter.trackerId?.toString().orEmpty(),
                ),
        )
    }

    override fun updateSorting(sorting: LibrarySorting) {
        storage.putString(
            key = KEY_SORTING,
            value =
                encodeFields(
                    "sort" to sorting.sort.name,
                    "ascending" to sorting.isAscending.toString(),
                    "removeArticles" to sorting.isTitleArticlesRemoved.toString(),
                ),
        )
    }

    override fun updateGrouping(grouping: LibraryGrouping) {
        storage.putString(key = KEY_GROUPING, value = grouping.name)
    }

    override fun updateBadgeSettings(settings: LibraryBadgeSettings) {
        storage.putString(
            key = KEY_BADGES,
            value =
                encodeFields(
                    "unreadMode" to settings.unreadMode.name,
                    "download" to settings.isDownloadBadgeShown.toString(),
                    "language" to settings.isLanguageBadgeShown.toString(),
                ),
        )
    }

    private fun decodeFilter(raw: String?): LibraryFilter {
        val fields = decodeFields(raw)
        val defaults = LibraryFilter()

        return LibraryFilter(
            mediaKind = enumOrNull<MediaKind>(fields["mediaKind"]),
            unread = enumOrNull<UnreadFilter>(fields["unread"]) ?: defaults.unread,
            downloaded = enumOrNull<FilterState>(fields["downloaded"]) ?: defaults.downloaded,
            completed = enumOrNull<FilterState>(fields["completed"]) ?: defaults.completed,
            tracked = enumOrNull<FilterState>(fields["tracked"]) ?: defaults.tracked,
            bookmarked = enumOrNull<FilterState>(fields["bookmarked"]) ?: defaults.bookmarked,
            seriesType = enumOrNull<SeriesType>(fields["seriesType"]),
            trackerId = fields["trackerId"]?.toLongOrNull(),
        )
    }

    private fun decodeSorting(raw: String?): LibrarySorting {
        val fields = decodeFields(raw)
        val defaults = LibrarySorting()

        return LibrarySorting(
            sort = enumOrNull<LibrarySort>(fields["sort"]) ?: defaults.sort,
            isAscending = booleanOrDefault(fields["ascending"], defaults.isAscending),
            isTitleArticlesRemoved = booleanOrDefault(fields["removeArticles"], defaults.isTitleArticlesRemoved),
        )
    }

    private fun decodeBadges(raw: String?): LibraryBadgeSettings {
        val fields = decodeFields(raw)
        val defaults = LibraryBadgeSettings()

        return LibraryBadgeSettings(
            unreadMode = enumOrNull<UnreadBadgeMode>(fields["unreadMode"]) ?: defaults.unreadMode,
            isDownloadBadgeShown = booleanOrDefault(fields["download"], defaults.isDownloadBadgeShown),
            isLanguageBadgeShown = booleanOrDefault(fields["language"], defaults.isLanguageBadgeShown),
        )
    }

    private fun encodeFields(vararg fields: Pair<String, String>): String =
        fields.joinToString(";") { (name, value) -> "$name=$value" }

    private fun decodeFields(raw: String?): Map<String, String> {
        if (raw.isNullOrEmpty()) return emptyMap()

        val entries =
            raw
                .split(";")
                .mapNotNull { entry ->
                    val separator = entry.indexOf('=')

                    if (separator <= 0) {
                        null
                    } else {
                        entry.substring(startIndex = 0, endIndex = separator) to
                            entry.substring(startIndex = separator + 1)
                    }
                }

        return entries.toMap()
    }

    private inline fun <reified T : Enum<T>> enumOrNull(value: String?): T? {
        if (value.isNullOrEmpty()) return null

        return enumValues<T>().firstOrNull { it.name == value }
    }

    private fun booleanOrDefault(
        value: String?,
        default: Boolean,
    ): Boolean =
        when (value) {
            "true" -> true
            "false" -> false
            else -> default
        }

    private companion object {
        const val KEY_FILTER = "library_filter"
        const val KEY_SORTING = "library_sorting"
        const val KEY_GROUPING = "library_grouping"
        const val KEY_BADGES = "library_badges"
    }
}
