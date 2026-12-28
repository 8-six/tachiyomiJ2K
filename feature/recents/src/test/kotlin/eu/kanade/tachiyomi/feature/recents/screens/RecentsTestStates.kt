package eu.kanade.tachiyomi.feature.recents.screens

import eu.kanade.tachiyomi.core.data.recents.RecentsWork
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.preferences.ShowRecentsDls
import eu.kanade.tachiyomi.domain.download.ChapterDownload
import eu.kanade.tachiyomi.domain.download.ChapterDownloadStatus
import eu.kanade.tachiyomi.domain.release.ReleaseConfidence
import eu.kanade.tachiyomi.feature.recents.state.HistoryChapter
import eu.kanade.tachiyomi.feature.recents.state.HistoryItem
import eu.kanade.tachiyomi.feature.recents.state.HistoryUiState
import eu.kanade.tachiyomi.feature.recents.state.RecentsDay
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadButtons
import eu.kanade.tachiyomi.feature.recents.state.RecentsItem
import eu.kanade.tachiyomi.feature.recents.state.RecentsQueue
import eu.kanade.tachiyomi.feature.recents.state.RecentsUiState
import eu.kanade.tachiyomi.feature.recents.state.UpcomingDay
import eu.kanade.tachiyomi.feature.recents.state.UpcomingRelease
import eu.kanade.tachiyomi.feature.recents.state.UpcomingUiState
import eu.kanade.tachiyomi.feature.recents.state.itemChapters
import eu.kanade.tachiyomi.feature.recents.state.recentsWork
import java.time.LocalDate
import java.time.LocalTime

private val notDownloaded = ChapterDownload(ChapterDownloadStatus.NOT_DOWNLOADED)

internal val TODAY: LocalDate = LocalDate.parse("2026-12-17")
internal val FRIEREN = recentsWork(id = 1L, title = "Frieren: Beyond Journey's End")
internal val BLUE = recentsWork(id = 2L, title = "Blue Period")
internal val LORD = recentsWork(id = 3L, title = "Lord of Mysteries", kind = MediaKind.NOVEL)
internal val DUNGEON = recentsWork(id = 4L, title = "Delicious in Dungeon")
internal val WITCH = recentsWork(id = 5L, title = "Witch Hat Atelier")

internal val FRIEREN_ITEM = item(date = TODAY, work = FRIEREN, numbers = 41..43)
internal val BLUE_ITEM = item(date = TODAY, work = BLUE, numbers = 15..15)
internal val DUNGEON_ITEM = item(date = TODAY.minusDays(1), work = DUNGEON, numbers = 51..60)

internal val RECENTS_STATE =
    RecentsUiState(
        today = TODAY,
        isLoading = false,
        tomorrow = listOf(release(LORD, 121), release(WITCH, 88), release(BLUE, 16)),
        days =
            listOf(
                RecentsDay(date = TODAY, items = listOf(FRIEREN_ITEM, BLUE_ITEM)),
                RecentsDay(
                    date = TODAY.minusDays(1),
                    items =
                        listOf(
                            DUNGEON_ITEM,
                            item(date = TODAY.minusDays(1), work = LORD, numbers = 120..120, isRead = true),
                        ),
                ),
                RecentsDay(
                    date = TODAY.minusDays(6),
                    items = listOf(item(date = TODAY.minusDays(6), work = WITCH, numbers = 87..87)),
                ),
            ),
        hasNovels = true,
        downloads =
            RecentsDownloadButtons(
                mode = ShowRecentsDls.All,
                works =
                    mapOf(
                        FRIEREN.key to
                            mapOf(
                                "/43" to ChapterDownload(ChapterDownloadStatus.DOWNLOADING, 0.6f),
                                "/42" to ChapterDownload(ChapterDownloadStatus.QUEUED),
                                "/41" to ChapterDownload(ChapterDownloadStatus.DOWNLOADED),
                            ),
                        BLUE.key to mapOf("/15" to ChapterDownload(ChapterDownloadStatus.NOT_DOWNLOADED)),
                        DUNGEON.key to (51..60).associate { "/$it" to notDownloaded },
                        LORD.key to mapOf("/120" to ChapterDownload(ChapterDownloadStatus.DOWNLOADED)),
                        WITCH.key to mapOf("/87" to ChapterDownload(ChapterDownloadStatus.ERROR)),
                    ),
            ),
    )

internal val QUEUE =
    RecentsQueue(workTitle = FRIEREN.title, chapterTitle = "Chapter 43", position = 2, total = 7, progress = 0.6f)

internal val FRIEREN_READ =
    historyItem(
        work = FRIEREN,
        date = TODAY,
        chapters =
            listOf(
                readChapter(number = 40, date = TODAY, time = "21:50", isRead = true),
                readChapter(number = 39, date = TODAY, time = "21:30", isRead = true),
                readChapter(number = 38, date = TODAY.minusDays(2), time = "09:05", isRead = true),
            ),
        nextChapterPath = "/41",
    )
internal val BLUE_READ =
    historyItem(
        work = BLUE,
        date = TODAY,
        chapters = listOf(readChapter(number = 15, date = TODAY, time = "14:32", position = 7L)),
    )
internal val LORD_READ =
    historyItem(
        work = LORD,
        date = TODAY.minusDays(1),
        chapters = listOf(readChapter(number = 120, date = TODAY.minusDays(1), time = "08:10", pagesLeft = 65L)),
    )

internal val HISTORY_STATE =
    HistoryUiState(
        today = TODAY,
        isLoading = false,
        items = listOf(BLUE_READ, FRIEREN_READ, LORD_READ),
        hasNovels = true,
    )

internal val UPCOMING_STATE =
    UpcomingUiState(
        isLoading = false,
        days =
            listOf(
                UpcomingDay(TODAY.plusDays(1), listOf(release(LORD, 121, interval = 1), release(WITCH, 88))),
                UpcomingDay(TODAY.plusDays(4), listOf(release(BLUE, 16, interval = 14))),
                UpcomingDay(
                    TODAY.plusDays(20),
                    listOf(release(work = DUNGEON, number = null, interval = 30, confidence = ReleaseConfidence.ROUGH)),
                ),
            ),
        hasNovels = true,
    )

private fun item(
    date: LocalDate,
    work: RecentsWork,
    numbers: IntRange,
    isRead: Boolean = false,
): RecentsItem =
    RecentsItem(key = "$date|${work.id}", work = work, chapters = itemChapters(numbers = numbers, isRead = isRead))

private fun release(
    work: RecentsWork,
    number: Int?,
    interval: Int = 7,
    confidence: ReleaseConfidence = ReleaseConfidence.REGULAR,
): UpcomingRelease =
    UpcomingRelease(
        key = "${work.id}|$interval",
        work = work,
        chapterNumber = number,
        intervalDays = interval,
        confidence = confidence,
    )

private fun historyItem(
    work: RecentsWork,
    date: LocalDate,
    chapters: List<HistoryChapter>,
    nextChapterPath: String = chapters.first().path,
): HistoryItem =
    HistoryItem(
        key = "${work.id}|${chapters.first().path}",
        work = work,
        date = date,
        readChapters = chapters,
        nextChapterPath = nextChapterPath,
    )

@Suppress("LongParameterList") // The chapter and where it was left.
private fun readChapter(
    number: Int,
    date: LocalDate,
    time: String,
    isRead: Boolean = false,
    position: Long = 0L,
    pagesLeft: Long = 0L,
): HistoryChapter =
    HistoryChapter(
        path = "/$number",
        title = "Chapter $number",
        number = number.toDouble(),
        isRead = isRead,
        position = position,
        pagesLeft = pagesLeft,
        readAt = date.atTime(LocalTime.parse(time)),
        lastRead = number.toLong(),
        readDuration = 0L,
    )
