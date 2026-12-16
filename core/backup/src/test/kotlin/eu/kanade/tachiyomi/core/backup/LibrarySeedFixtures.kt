package eu.kanade.tachiyomi.core.backup

import eu.kanade.tachiyomi.core.data.CategoryKey
import eu.kanade.tachiyomi.core.data.CategoryRecord
import eu.kanade.tachiyomi.core.data.ChapterRecord
import eu.kanade.tachiyomi.core.data.HighlightRecord
import eu.kanade.tachiyomi.core.data.HistoryRecord
import eu.kanade.tachiyomi.core.data.LibraryState
import eu.kanade.tachiyomi.core.data.MergedMemberRecord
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

internal object LibrarySeedFixtures {
    val categoryKey = CategoryKey(kind = MediaKind.MANGA, name = "Reading")
    val mainKey = WorkKey(sourceId = 10L, path = "/work")
    val readKey = WorkKey(sourceId = 11L, path = "/read")
    val memberKey = WorkKey(sourceId = 20L, path = "/member")
    val cover = byteArrayOf(1, 2, 3)

    @Suppress("LongMethod") // One shared snapshot fixture covers every restored field.
    fun richState(): LibraryState =
        LibraryState(
            categories =
                listOf(
                    CategoryRecord(
                        name = categoryKey.name,
                        kind = categoryKey.kind,
                        order = 2,
                        flags = 3,
                        mangaSort = 'a',
                        trackerStatus = 1,
                        updateInterval = 24,
                        dateAdded = 100,
                        dateModified = 200,
                    ),
                ),
            works =
                listOf(
                    WorkRecord(
                        work =
                            Work(
                                key = mainKey,
                                title = "Main work",
                                kind = MediaKind.MANGA,
                                isFavorite = true,
                            ),
                        metadata =
                            WorkMetadata(
                                author = "Author",
                                artist = "Artist",
                                description = "Description",
                                genres = listOf("Action", "Drama"),
                                status = 2,
                                thumbnailUrl = "https://example.test/cover",
                                dateAdded = 1234,
                                chapterFlags = 4,
                                viewerFlags = 5,
                                filteredScanlators = "Group",
                                scanlatorPriority = "Group",
                                smartMergeMode = 2,
                                preferredTracker = 1,
                                updateStrategy = 3,
                                memo = """{"m":1}""",
                                isContentTypeLocked = true,
                            ),
                        categoryKeys = listOf(categoryKey),
                        chapters =
                            listOf(
                                Chapter(
                                    path = "/work/ch1",
                                    title = "Chapter 1",
                                    sourceOrder = 1,
                                    position = ReadingPosition.Page(3),
                                    isRead = true,
                                    isBookmarked = true,
                                ),
                            ),
                        chapterDetails =
                            listOf(
                                ChapterRecord(
                                    path = "/work/ch1",
                                    title = "Chapter 1",
                                    sourceOrder = 1,
                                    position = 3,
                                    isRead = true,
                                    isBookmarked = true,
                                    scanlator = "Group",
                                    bookmarkColor = 4,
                                    isBlacklisted = true,
                                    dateFetch = 11,
                                    dateUpload = 12,
                                    pagesLeft = 5,
                                    chapterNumber = 1.5,
                                    memo = """{"c":1}""",
                                ),
                            ),
                        history = listOf(HistoryRecord(chapterPath = "/work/ch1", lastRead = 100, readDuration = 30)),
                        tracking =
                            listOf(
                                TrackingRecord(
                                    syncId = 1,
                                    libraryId = 2,
                                    mediaId = 99,
                                    trackingUrl = "https://track.example.test",
                                    title = "Tracked",
                                    lastChapterRead = 2.5f,
                                    totalChapters = 10,
                                    score = 8.5f,
                                    status = 1,
                                    startedReadingDate = 30,
                                    finishedReadingDate = 40,
                                    isPrivate = true,
                                ),
                            ),
                        customInfo =
                            WorkCustomInfo(
                                title = "Custom title",
                                author = "Custom author",
                                artist = "Custom artist",
                                description = "Custom description",
                                genres = listOf("Custom genre"),
                                status = 2,
                                cover = WorkCustomCover(cover),
                            ),
                        highlights =
                            listOf(
                                HighlightRecord(
                                    workKey = mainKey,
                                    chapterPath = "/work/ch1",
                                    start = 1,
                                    end = 4,
                                    text = "highlight text",
                                    color = 2,
                                    note = "highlight note",
                                    dateCreated = 50,
                                ),
                            ),
                        mergedMembers =
                            listOf(
                                MergedMemberRecord(
                                    memberKey = memberKey,
                                    priority = 2,
                                    isInfo = true,
                                    getChapterUpdates = false,
                                    title = "Member title",
                                    thumbnailUrl = "https://example.test/member",
                                    kind = MediaKind.MANGA,
                                ),
                            ),
                    ),
                    WorkRecord(
                        work =
                            Work(
                                key = readKey,
                                title = "Read work",
                                kind = MediaKind.MANGA,
                                isFavorite = false,
                            ),
                        chapters =
                            listOf(
                                Chapter(
                                    path = "/read/ch1",
                                    title = "Read chapter",
                                    sourceOrder = 1,
                                    position = ReadingPosition.Page(2),
                                    isRead = true,
                                    isBookmarked = false,
                                ),
                            ),
                        chapterDetails =
                            listOf(
                                ChapterRecord(
                                    path = "/read/ch1",
                                    title = "Read chapter",
                                    sourceOrder = 1,
                                    position = 2,
                                    isRead = true,
                                ),
                            ),
                    ),
                ),
        )
}
