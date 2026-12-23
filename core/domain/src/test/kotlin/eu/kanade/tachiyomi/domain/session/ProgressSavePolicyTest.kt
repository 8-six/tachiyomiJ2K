package eu.kanade.tachiyomi.domain.session

import eu.kanade.tachiyomi.core.domain.MediaKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource

class ProgressSavePolicyTest {
    private val policy = ProgressSavePolicy(debounceMillis = 1_000L, minimumPositionDelta = 5L)

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `progress below debounce and delta thresholds is deferred`(kind: MediaKind) {
        val saved = progressSnapshot(chapterPath = "/c", kind = kind, index = 3L)
        val candidate = progressSnapshot(chapterPath = "/c", kind = kind, index = 4L)
        val request =
            ProgressSaveRequest(
                kind = kind,
                saved = saved,
                candidate = candidate,
                elapsedSinceLastSaveMillis = 500L,
                isAtChapterEnd = false,
            )

        assertEquals(
            ProgressSaveDecision.Skip(reason = ProgressSkipReason.BELOW_THRESHOLD),
            policy.decide(request = request),
        )
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `elapsed debounce saves progress`(kind: MediaKind) {
        val saved = progressSnapshot(chapterPath = "/c", kind = kind, index = 3L)
        val candidate = progressSnapshot(chapterPath = "/c", kind = kind, index = 4L)
        val request =
            ProgressSaveRequest(
                kind = kind,
                saved = saved,
                candidate = candidate,
                elapsedSinceLastSaveMillis = 1_000L,
                isAtChapterEnd = false,
            )

        assertEquals(
            ProgressSaveDecision.Save(progress = candidate),
            policy.decide(request = request),
        )
    }

    @Test
    fun `a novel's characters wait out the debounce however many have passed`() {
        val request =
            ProgressSaveRequest(
                kind = MediaKind.NOVEL,
                saved = progressSnapshot(chapterPath = "/c", kind = MediaKind.NOVEL, index = 3L),
                candidate = progressSnapshot(chapterPath = "/c", kind = MediaKind.NOVEL, index = 400L),
                elapsedSinceLastSaveMillis = 100L,
                isAtChapterEnd = false,
            )

        assertEquals(
            ProgressSaveDecision.Skip(reason = ProgressSkipReason.BELOW_THRESHOLD),
            policy.decide(request = request),
        )
    }

    @ParameterizedTest
    @EnumSource(value = MediaKind::class, names = ["MANGA"])
    fun `page delta saves before debounce`(kind: MediaKind) {
        val saved = progressSnapshot(chapterPath = "/c", kind = kind, index = 3L)
        val candidate = progressSnapshot(chapterPath = "/c", kind = kind, index = 8L)
        val request =
            ProgressSaveRequest(
                kind = kind,
                saved = saved,
                candidate = candidate,
                elapsedSinceLastSaveMillis = 100L,
                isAtChapterEnd = false,
            )

        assertEquals(
            ProgressSaveDecision.Save(progress = candidate),
            policy.decide(request = request),
        )
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `reaching the end marks read regardless of thresholds`(kind: MediaKind) {
        val saved = progressSnapshot(chapterPath = "/c", kind = kind, index = 3L)
        val candidate = progressSnapshot(chapterPath = "/c", kind = kind, index = 9L)
        val request =
            ProgressSaveRequest(
                kind = kind,
                saved = saved,
                candidate = candidate,
                elapsedSinceLastSaveMillis = 0L,
                isAtChapterEnd = true,
            )

        assertEquals(
            ProgressSaveDecision.Save(progress = candidate.copy(isRead = true)),
            policy.decide(request = request),
        )
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `candidate marked read saves at the same position`(kind: MediaKind) {
        val saved = progressSnapshot(chapterPath = "/c", kind = kind, index = 3L)
        val candidate = progressSnapshot(chapterPath = "/c", kind = kind, index = 3L, isRead = true)
        val request =
            ProgressSaveRequest(
                kind = kind,
                saved = saved,
                candidate = candidate,
                elapsedSinceLastSaveMillis = 0L,
                isAtChapterEnd = false,
            )

        assertEquals(
            ProgressSaveDecision.Save(progress = saved.copy(isRead = true)),
            policy.decide(request = request),
        )
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `progress never regresses`(kind: MediaKind) {
        val saved = progressSnapshot(chapterPath = "/c", kind = kind, index = 5L)
        val candidate = progressSnapshot(chapterPath = "/c", kind = kind, index = 2L)
        val request =
            ProgressSaveRequest(
                kind = kind,
                saved = saved,
                candidate = candidate,
                elapsedSinceLastSaveMillis = 5_000L,
                isAtChapterEnd = false,
            )

        assertEquals(
            ProgressSaveDecision.Skip(reason = ProgressSkipReason.REGRESSED),
            policy.decide(request = request),
        )
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `already read progress is not rewritten`(kind: MediaKind) {
        val saved = progressSnapshot(chapterPath = "/c", kind = kind, index = 5L, isRead = true)
        val candidate = progressSnapshot(chapterPath = "/c", kind = kind, index = 9L)
        val request =
            ProgressSaveRequest(
                kind = kind,
                saved = saved,
                candidate = candidate,
                elapsedSinceLastSaveMillis = 5_000L,
                isAtChapterEnd = true,
                isForced = true,
            )

        assertEquals(
            ProgressSaveDecision.Skip(reason = ProgressSkipReason.ALREADY_READ),
            policy.decide(request = request),
        )
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `forced save bypasses thresholds`(kind: MediaKind) {
        val saved = progressSnapshot(chapterPath = "/c", kind = kind, index = 3L)
        val candidate = progressSnapshot(chapterPath = "/c", kind = kind, index = 4L)
        val request =
            ProgressSaveRequest(
                kind = kind,
                saved = saved,
                candidate = candidate,
                elapsedSinceLastSaveMillis = 0L,
                isAtChapterEnd = false,
                isForced = true,
            )

        assertEquals(
            ProgressSaveDecision.Save(progress = candidate),
            policy.decide(request = request),
        )
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `unchanged progress is skipped`(kind: MediaKind) {
        val saved = progressSnapshot(chapterPath = "/c", kind = kind, index = 3L)
        val candidate = progressSnapshot(chapterPath = "/c", kind = kind, index = 3L)
        val request =
            ProgressSaveRequest(
                kind = kind,
                saved = saved,
                candidate = candidate,
                elapsedSinceLastSaveMillis = 5_000L,
                isAtChapterEnd = false,
            )

        assertEquals(
            ProgressSaveDecision.Skip(reason = ProgressSkipReason.UNCHANGED),
            policy.decide(request = request),
        )
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `regressed progress at the end marks read without lowering the position`(kind: MediaKind) {
        val saved = progressSnapshot(chapterPath = "/c", kind = kind, index = 5L)
        val candidate = progressSnapshot(chapterPath = "/c", kind = kind, index = 2L)
        val request =
            ProgressSaveRequest(
                kind = kind,
                saved = saved,
                candidate = candidate,
                elapsedSinceLastSaveMillis = 0L,
                isAtChapterEnd = true,
            )

        assertEquals(
            ProgressSaveDecision.Save(progress = saved.copy(isRead = true)),
            policy.decide(request = request),
        )
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `chapter path mismatch is invalid`(kind: MediaKind) {
        val saved = progressSnapshot(chapterPath = "/first", kind = kind, index = 3L)
        val candidate = progressSnapshot(chapterPath = "/second", kind = kind, index = 4L)
        val request =
            ProgressSaveRequest(
                kind = kind,
                saved = saved,
                candidate = candidate,
                elapsedSinceLastSaveMillis = 1_000L,
                isAtChapterEnd = false,
            )

        assertEquals(
            ProgressSaveDecision.Invalid(
                failure = SessionFailure.ChapterPathMismatch(expectedPath = "/first", actualPath = "/second"),
            ),
            policy.decide(request = request),
        )
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `saved position from the other format is invalid`(kind: MediaKind) {
        val other = oppositeKind(kind = kind)
        val saved = progressSnapshot(chapterPath = "/c", kind = other, index = 3L)
        val candidate = progressSnapshot(chapterPath = "/c", kind = kind, index = 4L)
        val request =
            ProgressSaveRequest(
                kind = kind,
                saved = saved,
                candidate = candidate,
                elapsedSinceLastSaveMillis = 1_000L,
                isAtChapterEnd = false,
            )

        assertEquals(
            ProgressSaveDecision.Invalid(
                failure =
                    SessionFailure.PositionFormatMismatch(
                        chapterPath = "/c",
                        expected = kind,
                        actual = other,
                    ),
            ),
            policy.decide(request = request),
        )
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `candidate position from the other format is invalid`(kind: MediaKind) {
        val other = oppositeKind(kind = kind)
        val saved = progressSnapshot(chapterPath = "/c", kind = kind, index = 3L)
        val candidate = progressSnapshot(chapterPath = "/c", kind = other, index = 4L)
        val request =
            ProgressSaveRequest(
                kind = kind,
                saved = saved,
                candidate = candidate,
                elapsedSinceLastSaveMillis = 1_000L,
                isAtChapterEnd = false,
            )

        assertEquals(
            ProgressSaveDecision.Invalid(
                failure =
                    SessionFailure.PositionFormatMismatch(
                        chapterPath = "/c",
                        expected = kind,
                        actual = other,
                    ),
            ),
            policy.decide(request = request),
        )
    }

    @Test
    fun `negative elapsed time is rejected`() {
        val saved = progressSnapshot(chapterPath = "/c", kind = MediaKind.MANGA, index = 3L)
        val request =
            ProgressSaveRequest(
                kind = MediaKind.MANGA,
                saved = saved,
                candidate = saved,
                elapsedSinceLastSaveMillis = -1L,
                isAtChapterEnd = false,
            )

        assertThrows(IllegalArgumentException::class.java) { policy.decide(request = request) }
    }

    @Test
    fun `negative policy values are rejected`() {
        val error =
            assertThrows(IllegalArgumentException::class.java) {
                ProgressSavePolicy(debounceMillis = -1L, minimumPositionDelta = 1L)
            }

        val deltaError =
            assertThrows(IllegalArgumentException::class.java) {
                ProgressSavePolicy(debounceMillis = 1L, minimumPositionDelta = -1L)
            }

        assertTrue(error.message.orEmpty().contains("-1"))
        assertTrue(deltaError.message.orEmpty().contains("-1"))
    }

    @Test
    fun `zero thresholds save any position change`() {
        val immediate = ProgressSavePolicy(debounceMillis = 0L, minimumPositionDelta = 0L)
        val saved = progressSnapshot(chapterPath = "/c", kind = MediaKind.NOVEL, index = 3L)
        val candidate = progressSnapshot(chapterPath = "/c", kind = MediaKind.NOVEL, index = 4L)
        val request =
            ProgressSaveRequest(
                kind = MediaKind.NOVEL,
                saved = saved,
                candidate = candidate,
                elapsedSinceLastSaveMillis = 0L,
                isAtChapterEnd = false,
            )

        assertEquals(ProgressSaveDecision.Save(progress = candidate), immediate.decide(request = request))
    }
}
