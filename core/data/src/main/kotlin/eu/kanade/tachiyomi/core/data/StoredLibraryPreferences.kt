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
                FieldCodec.encode(
                    "mediaKind" to filter.mediaKind?.name.orEmpty(),
                    "unread" to filter.unread.name,
                    "downloaded" to filter.downloaded.name,
                    "completed" to filter.completed.name,
                    "tracked" to filter.tracked.name,
                    "bookmarked" to filter.bookmarked.name,
                    "seriesType" to filter.seriesType?.name.orEmpty(),
                    "trackerId" to filter.trackerId?.toString().orEmpty(),
                    "tags" to filter.tags.joinToString(TAG_SEPARATOR),
                    "sourceId" to filter.sourceId?.toString().orEmpty(),
                    "languageTag" to filter.languageTag.orEmpty(),
                ),
        )
    }

    override fun updateSorting(sorting: LibrarySorting) {
        storage.putString(
            key = KEY_SORTING,
            value =
                FieldCodec.encode(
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
                FieldCodec.encode(
                    "unreadMode" to settings.unreadMode.name,
                    "download" to settings.isDownloadBadgeShown.toString(),
                    "language" to settings.isLanguageBadgeShown.toString(),
                ),
        )
    }

    private fun decodeFilter(raw: String?): LibraryFilter {
        val fields = FieldCodec.decode(raw)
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
            tags =
                fields["tags"]
                    ?.takeIf { it.isNotEmpty() }
                    ?.split(TAG_SEPARATOR)
                    .orEmpty(),
            sourceId = fields["sourceId"]?.toLongOrNull(),
            languageTag = fields["languageTag"]?.takeIf { it.isNotEmpty() },
        )
    }

    private fun decodeSorting(raw: String?): LibrarySorting {
        val fields = FieldCodec.decode(raw)
        val defaults = LibrarySorting()

        return LibrarySorting(
            sort = enumOrNull<LibrarySort>(fields["sort"]) ?: defaults.sort,
            isAscending = booleanOrDefault(fields["ascending"], defaults.isAscending),
            isTitleArticlesRemoved = booleanOrDefault(fields["removeArticles"], defaults.isTitleArticlesRemoved),
        )
    }

    private fun decodeBadges(raw: String?): LibraryBadgeSettings {
        val fields = FieldCodec.decode(raw)
        val defaults = LibraryBadgeSettings()

        return LibraryBadgeSettings(
            unreadMode = enumOrNull<UnreadBadgeMode>(fields["unreadMode"]) ?: defaults.unreadMode,
            isDownloadBadgeShown = booleanOrDefault(fields["download"], defaults.isDownloadBadgeShown),
            isLanguageBadgeShown = booleanOrDefault(fields["language"], defaults.isLanguageBadgeShown),
        )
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

    private object FieldCodec {
        private const val ESCAPE_CHAR = '\\'
        private const val FIELD_SEPARATOR = ';'
        private const val VALUE_SEPARATOR = '='
        private val ESCAPABLE_CHARS = setOf(ESCAPE_CHAR, FIELD_SEPARATOR, VALUE_SEPARATOR)

        fun encode(vararg fields: Pair<String, String>): String =
            fields.joinToString(FIELD_SEPARATOR.toString()) { (name, value) ->
                "$name$VALUE_SEPARATOR${escape(value)}"
            }

        fun decode(raw: String?): Map<String, String> {
            if (raw.isNullOrEmpty()) return emptyMap()

            val fields = linkedMapOf<String, String>()

            for (entry in splitEscaped(raw, FIELD_SEPARATOR)) {
                val separator = entry.indexOf(VALUE_SEPARATOR)

                if (separator > 0) {
                    fields[entry.substring(startIndex = 0, endIndex = separator)] =
                        unescape(entry.substring(startIndex = separator + 1))
                }
            }

            return fields
        }

        private fun escape(value: String): String =
            buildString(value.length) {
                for (character in value) {
                    if (
                        character == ESCAPE_CHAR ||
                        character == FIELD_SEPARATOR ||
                        character == VALUE_SEPARATOR
                    ) {
                        append(ESCAPE_CHAR)
                    }

                    append(character)
                }
            }

        private fun splitEscaped(
            raw: String,
            separator: Char,
        ): List<String> {
            val entries = mutableListOf<String>()
            val entry = StringBuilder()
            var isEscaped = false

            for (character in raw) {
                when {
                    isEscaped -> {
                        entry.append(ESCAPE_CHAR).append(character)
                        isEscaped = false
                    }

                    character == ESCAPE_CHAR -> {
                        isEscaped = true
                    }

                    character == separator -> {
                        entries += entry.toString()
                        entry.clear()
                    }

                    else -> {
                        entry.append(character)
                    }
                }
            }

            if (isEscaped) entry.append(ESCAPE_CHAR)
            entries += entry.toString()

            return entries
        }

        private fun unescape(value: String): String {
            if (ESCAPE_CHAR !in value) return value

            val result = StringBuilder(value.length)
            var index = 0

            while (index < value.length) {
                val character = value[index]
                val next = value.getOrNull(index + 1)

                if (character == ESCAPE_CHAR && next != null && next in ESCAPABLE_CHARS) {
                    result.append(next)
                    index += 2
                } else {
                    result.append(character)
                    index += 1
                }
            }

            return result.toString()
        }
    }

    private companion object {
        const val KEY_FILTER = "library_filter"
        const val KEY_SORTING = "library_sorting"
        const val KEY_GROUPING = "library_grouping"
        const val KEY_BADGES = "library_badges"
        const val TAG_SEPARATOR = "\u001F"
    }
}
