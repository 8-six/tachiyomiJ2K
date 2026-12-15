package eu.kanade.tachiyomi.core.backup

import eu.kanade.tachiyomi.core.data.CategoryKey
import eu.kanade.tachiyomi.core.data.CategoryRecord
import eu.kanade.tachiyomi.core.data.HistoryRecord
import eu.kanade.tachiyomi.core.data.LibraryState
import eu.kanade.tachiyomi.core.data.TrackingRecord
import eu.kanade.tachiyomi.core.data.WorkCustomCover
import eu.kanade.tachiyomi.core.data.WorkCustomInfo
import eu.kanade.tachiyomi.core.data.WorkMetadata
import eu.kanade.tachiyomi.core.data.WorkRecord
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey

internal class LegacyBackupDecoder {
    fun decode(backup: LegacyBackup): DecodedBackup {
        val ignored = mutableListOf<BackupIgnoredItem>()
        val categories = decodeCategories(backup.categories, ignored)
        val categoriesByOrder = categories.groupBy { Pair(it.kind, it.order) }
        val works = decodeWorks(backup.entries, categoriesByOrder, ignored)

        return DecodedBackup(
            state = LibraryState(categories = categories, works = works),
            ignored = ignored,
        )
    }

    private fun decodeCategories(
        source: List<LegacyCategory>,
        ignored: MutableList<BackupIgnoredItem>,
    ): List<CategoryRecord> {
        val seen = mutableSetOf<CategoryKey>()
        val categories = mutableListOf<CategoryRecord>()

        for (category in source) {
            val location = "category ${category.contentType}:${category.name}"
            val kind = kindFor(category.contentType)
            val key = kind?.let { CategoryKey(kind = it, name = category.name) }
            val reason =
                when {
                    category.name.isBlank() -> "empty category name"
                    key == null -> "unknown content type ${category.contentType}"
                    !seen.add(key) -> "duplicate category"
                    else -> null
                }

            if (reason != null) {
                ignored += BackupIgnoredItem(location = location, reason = reason)
            } else {
                val categoryKey = checkNotNull(key)

                categories +=
                    CategoryRecord(
                        name = category.name,
                        kind = categoryKey.kind,
                        order = category.order,
                        flags = category.flags,
                        mangaSort = category.mangaSort,
                        parentName = category.parentName?.takeIf { it.isNotBlank() },
                        trackerStatus = category.trackerStatus,
                        updateInterval = category.updateInterval,
                        dateAdded = category.dateAdded,
                        dateModified = category.dateModified,
                    )
            }
        }

        return categories
    }

    private fun decodeWorks(
        source: List<LegacyWork>,
        categoriesByOrder: Map<Pair<MediaKind, Int>, List<CategoryRecord>>,
        ignored: MutableList<BackupIgnoredItem>,
    ): List<WorkRecord> {
        val seen = mutableSetOf<WorkKey>()
        val works = mutableListOf<WorkRecord>()

        for (entry in source) {
            val location = "work ${entry.source}:${entry.url}"
            val kind = kindFor(entry.contentType)
            val key = WorkKey(sourceId = entry.source, path = entry.url)
            val reason =
                when {
                    entry.url.isBlank() -> "empty work url"
                    kind == null -> "unknown content type ${entry.contentType}"
                    !seen.add(key) -> "duplicate work"
                    else -> null
                }

            if (reason != null) {
                ignored += BackupIgnoredItem(location = location, reason = reason)
            } else {
                works +=
                    decodeWorkEntry(
                        entry = entry,
                        kind = checkNotNull(kind),
                        categoriesByOrder = categoriesByOrder,
                        location = location,
                        ignored = ignored,
                    )
            }
        }

        return works
    }

    private fun decodeWorkEntry(
        entry: LegacyWork,
        kind: MediaKind,
        categoriesByOrder: Map<Pair<MediaKind, Int>, List<CategoryRecord>>,
        location: String,
        ignored: MutableList<BackupIgnoredItem>,
    ): WorkRecord {
        val categoryKeys =
            decodeWorkCategories(
                entry = entry,
                kind = kind,
                categoriesByOrder = categoriesByOrder,
                location = location,
                ignored = ignored,
            )
        val chapters =
            decodeChapters(
                entry = entry,
                kind = kind,
                location = location,
                ignored = ignored,
            )
        val history = decodeHistory(entry, location, ignored)
        val tracking = decodeTracking(entry, location, ignored)
        val customInfo = decodeCustomInfo(entry, location, ignored)
        val metadata =
            WorkMetadata(
                author = entry.author,
                artist = entry.artist,
                description = entry.description,
                genres = entry.genre,
                status = entry.status,
                thumbnailUrl = entry.thumbnailUrl,
                dateAdded = entry.dateAdded,
                chapterFlags = entry.chapterFlags,
                viewerFlags = entry.viewerFlags ?: entry.viewer,
            )

        return WorkRecord(
            work =
                Work(
                    key = WorkKey(sourceId = entry.source, path = entry.url),
                    title = entry.title,
                    kind = kind,
                    isFavorite = entry.favorite,
                ),
            metadata = metadata,
            categoryKeys = categoryKeys,
            chapters = chapters,
            history = history,
            tracking = tracking,
            customInfo = customInfo,
        )
    }

    private fun decodeCustomInfo(
        entry: LegacyWork,
        location: String,
        ignored: MutableList<BackupIgnoredItem>,
    ): WorkCustomInfo? {
        val rawCover = entry.customCover?.takeIf { it.isNotEmpty() }
        val cover =
            when {
                rawCover == null -> {
                    null
                }

                rawCover.size > WorkCustomCover.MAX_BYTES -> {
                    ignored +=
                        BackupIgnoredItem(
                            location = "$location custom cover",
                            reason = "custom cover exceeds ${WorkCustomCover.MAX_BYTES} bytes",
                        )
                    null
                }

                else -> {
                    WorkCustomCover(rawCover)
                }
            }

        val title = entry.customTitle?.takeIf { it.isNotBlank() }
        val status = entry.customStatus?.takeIf { it > 0 }
        val genres =
            if (entry.customGenresOverridden == true) entry.customGenre.orEmpty() else entry.customGenre
        val hasFields =
            title != null ||
                entry.customArtist != null ||
                entry.customAuthor != null ||
                entry.customDescription != null ||
                genres != null ||
                status != null

        if (!hasFields && cover == null) return null

        return WorkCustomInfo(
            title = title,
            author = entry.customAuthor,
            artist = entry.customArtist,
            description = entry.customDescription,
            genres = genres,
            status = status,
            cover = cover,
            hasCover = cover != null,
        )
    }

    private fun decodeWorkCategories(
        entry: LegacyWork,
        kind: MediaKind,
        categoriesByOrder: Map<Pair<MediaKind, Int>, List<CategoryRecord>>,
        location: String,
        ignored: MutableList<BackupIgnoredItem>,
    ): List<CategoryKey> {
        val keys = mutableListOf<CategoryKey>()
        val seen = mutableSetOf<CategoryKey>()

        for (order in entry.categories) {
            val matches = categoriesByOrder[Pair(kind, order)]
            val reason =
                when {
                    matches == null -> "unknown category order $order"
                    matches.size != 1 -> "ambiguous category order $order"
                    else -> null
                }

            if (reason != null) {
                ignored += BackupIgnoredItem(location = location, reason = reason)
            } else if (matches != null) {
                val key = CategoryKey(kind = kind, name = matches.single().name)

                if (seen.add(key)) {
                    keys += key
                }
            }
        }

        return keys
    }

    private fun decodeChapters(
        entry: LegacyWork,
        kind: MediaKind,
        location: String,
        ignored: MutableList<BackupIgnoredItem>,
    ): List<Chapter> {
        val seen = mutableSetOf<String>()
        val chapters = mutableListOf<Chapter>()

        for (chapter in entry.chapters) {
            val chapterLocation = "$location chapter ${chapter.url}"
            val reason =
                when {
                    chapter.url.isBlank() -> "empty chapter url"
                    chapter.position < 0 -> "negative chapter position"
                    !seen.add(chapter.url) -> "duplicate chapter"
                    else -> null
                }

            if (reason != null) {
                ignored += BackupIgnoredItem(location = chapterLocation, reason = reason)
            } else {
                val position =
                    when (kind) {
                        MediaKind.MANGA -> ReadingPosition.Page(chapter.position)
                        MediaKind.NOVEL -> ReadingPosition.Text(chapter.position)
                    }

                chapters +=
                    Chapter(
                        path = chapter.url,
                        title = chapter.name,
                        sourceOrder = chapter.sourceOrder,
                        position = position,
                        isRead = chapter.read,
                        isBookmarked = chapter.bookmarked,
                    )
            }
        }

        return chapters
    }

    private fun decodeHistory(
        entry: LegacyWork,
        location: String,
        ignored: MutableList<BackupIgnoredItem>,
    ): List<HistoryRecord> {
        val entries =
            entry.brokenHistory.map {
                LegacyHistory(url = it.url, lastRead = it.lastRead, readDuration = it.readDuration)
            } + entry.history
        val byPath = LinkedHashMap<String, HistoryRecord>()

        for (item in entries) {
            val itemLocation = "$location history ${item.url}"
            val reason =
                when {
                    item.url.isBlank() -> "empty history url"
                    item.lastRead < 0 || item.readDuration < 0 -> "negative history value"
                    else -> null
                }

            if (reason != null) {
                ignored += BackupIgnoredItem(location = itemLocation, reason = reason)
            } else {
                val previous = byPath[item.url]

                byPath[item.url] =
                    if (previous == null) {
                        HistoryRecord(
                            chapterPath = item.url,
                            lastRead = item.lastRead,
                            readDuration = item.readDuration,
                        )
                    } else {
                        HistoryRecord(
                            chapterPath = item.url,
                            lastRead = maxOf(a = previous.lastRead, b = item.lastRead),
                            readDuration = maxOf(a = previous.readDuration, b = item.readDuration),
                        )
                    }
            }
        }

        return byPath.values.toList()
    }

    private fun decodeTracking(
        entry: LegacyWork,
        location: String,
        ignored: MutableList<BackupIgnoredItem>,
    ): List<TrackingRecord> {
        val seen = mutableSetOf<Int>()
        val tracks = mutableListOf<TrackingRecord>()

        for (track in entry.tracking) {
            val trackLocation = "$location track ${track.syncId}"
            val reason =
                when {
                    track.lastChapterRead < 0 || track.totalChapters < 0 -> "negative tracking value"
                    !seen.add(track.syncId) -> "duplicate tracking service"
                    else -> null
                }

            if (reason != null) {
                ignored += BackupIgnoredItem(location = trackLocation, reason = reason)
            } else {
                val mediaId = if (track.mediaIdInt != 0) track.mediaIdInt.toLong() else track.mediaId

                tracks +=
                    TrackingRecord(
                        syncId = track.syncId,
                        libraryId = track.libraryId,
                        mediaId = mediaId,
                        trackingUrl = track.trackingUrl,
                        title = track.title,
                        lastChapterRead = track.lastChapterRead,
                        totalChapters = track.totalChapters,
                        score = track.score,
                        status = track.status,
                        startedReadingDate = track.startedReadingDate,
                        finishedReadingDate = track.finishedReadingDate,
                        isPrivate = track.isPrivate,
                    )
            }
        }

        return tracks
    }

    private fun kindFor(contentType: Int): MediaKind? =
        when (contentType) {
            LEGACY_MANGA -> MediaKind.MANGA
            LEGACY_NOVEL -> MediaKind.NOVEL
            else -> null
        }

    private companion object {
        const val LEGACY_MANGA = 0
        const val LEGACY_NOVEL = 1
    }
}
