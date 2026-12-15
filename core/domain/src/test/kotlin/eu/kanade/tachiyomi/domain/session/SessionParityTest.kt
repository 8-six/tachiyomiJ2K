package eu.kanade.tachiyomi.domain.session

import eu.kanade.tachiyomi.core.domain.MediaKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource

class SessionParityTest {
    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `the shared session rules apply to manga and novel`(kind: MediaKind) {
        val first =
            sessionChapter(
                path = "/1",
                kind = kind,
                sourceOrder = 3L,
                positionIndex = 4L,
                isRead = true,
            )
        val second =
            sessionChapter(
                path = "/2",
                kind = kind,
                sourceOrder = 2L,
                positionIndex = 3L,
            )
        val third = sessionChapter(path = "/3", kind = kind, sourceOrder = 1L)
        val opened =
            (
                openReadingSession(
                    kind = kind,
                    chapters = listOf(third, first, second),
                    currentChapterPath = "/2",
                    isReadSkipped = true,
                ) as ReadingSessionResult.Ready
            ).session

        assertEquals(listOf(first, second, third), opened.orderedChapters)
        assertEquals(listOf(second, third), opened.visibleChapters)
        assertEquals(third, opened.nextChapter)
        assertNull(opened.previousChapter)
        assertEquals(
            ResumePositionResult.Ready(position = positionFor(kind = kind, index = 3L)),
            resumePosition(chapter = second, kind = kind, contentLength = 10),
        )
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `the shared progress and preload rules apply to manga and novel`(kind: MediaKind) {
        val saved = progressSnapshot(chapterPath = "/2", kind = kind, index = 3L)
        val candidate = progressSnapshot(chapterPath = "/2", kind = kind, index = 9L)
        val policy = ProgressSavePolicy(debounceMillis = 1_000L, minimumPositionDelta = 4L)
        val decision =
            policy.decide(
                request =
                    ProgressSaveRequest(
                        kind = kind,
                        saved = saved,
                        candidate = candidate,
                        elapsedSinceLastSaveMillis = 0L,
                        isAtChapterEnd = true,
                    ),
            )
        val next = sessionChapter(path = "/3", kind = kind)
        val preload =
            PreloadPolicy().decide(
                request =
                    PreloadRequest(
                        nextChapter = next,
                        currentPositionIndex = 9L,
                        currentContentLength = 10,
                        nextChapterState = ChapterLoadState.NOT_LOADED,
                        isNextChapterDownloaded = true,
                        isOnline = false,
                    ),
            )

        assertEquals(
            ProgressSaveDecision.Save(progress = candidate.copy(isRead = true)),
            decision,
        )
        assertEquals(
            PreloadDecision.Preload(chapterPath = "/3", origin = ContentOrigin.DOWNLOADED),
            preload,
        )
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `history rules are independent of the media format`(kind: MediaKind) {
        val workKey = testWorkKey()
        val chapter = sessionChapter(path = "/2", kind = kind)
        val first =
            recordHistory(
                entries = emptyList(),
                workKey = workKey,
                chapterPath = chapter.path,
                readAt = 100L,
                sessionDurationMillis = 20L,
            )
        val updated =
            recordHistory(
                entries = first,
                workKey = workKey,
                chapterPath = chapter.path,
                readAt = 200L,
                sessionDurationMillis = 30L,
            )

        assertEquals(
            listOf(HistoryEntry(workKey = workKey, chapterPath = "/2", lastReadAt = 200L, readDurationMillis = 50L)),
            updated,
        )
    }
}
