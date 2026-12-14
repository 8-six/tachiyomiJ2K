package eu.kanade.tachiyomi.domain.session

import eu.kanade.tachiyomi.core.domain.MediaKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import org.junit.jupiter.params.provider.ValueSource

class PreloadPolicyTest {
    private val policy = PreloadPolicy()

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `missing next chapter is skipped`(kind: MediaKind) {
        val request =
            request(kind = kind)
                .copy(nextChapter = null, isNextChapterDownloaded = true)

        assertEquals(
            PreloadDecision.Skip(reason = PreloadSkipReason.NO_NEXT_CHAPTER),
            policy.decide(request = request),
        )
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `loaded next chapter is skipped`(kind: MediaKind) {
        val request = request(kind = kind, nextChapterState = ChapterLoadState.LOADED)

        assertEquals(
            PreloadDecision.Skip(reason = PreloadSkipReason.ALREADY_LOADED),
            policy.decide(request = request),
        )
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `loading next chapter is skipped`(kind: MediaKind) {
        val request = request(kind = kind, nextChapterState = ChapterLoadState.LOADING)

        assertEquals(
            PreloadDecision.Skip(reason = PreloadSkipReason.IS_LOADING),
            policy.decide(request = request),
        )
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `failed next chapter can be retried`(kind: MediaKind) {
        val request =
            request(
                kind = kind,
                currentPositionIndex = 8L,
                currentContentLength = 10,
                nextChapterState = ChapterLoadState.FAILED,
                isNextChapterDownloaded = true,
            )

        assertEquals(
            PreloadDecision.Preload(chapterPath = "/next", origin = ContentOrigin.DOWNLOADED),
            policy.decide(request = request),
        )
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `progress below trigger is skipped`(kind: MediaKind) {
        val request =
            request(
                kind = kind,
                currentPositionIndex = 7L,
                currentContentLength = 10,
            )

        assertEquals(
            PreloadDecision.Skip(reason = PreloadSkipReason.NOT_NEAR_END),
            policy.decide(request = request),
        )
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `progress at trigger percent preloads`(kind: MediaKind) {
        val request =
            request(
                kind = kind,
                currentPositionIndex = 8L,
                currentContentLength = 10,
                isNextChapterDownloaded = true,
            )

        assertEquals(
            PreloadDecision.Preload(chapterPath = "/next", origin = ContentOrigin.DOWNLOADED),
            policy.decide(request = request),
        )
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `transition visibility triggers preload without content length`(kind: MediaKind) {
        val request =
            request(
                kind = kind,
                currentPositionIndex = 0L,
                currentContentLength = null,
            ).copy(isTransitionVisible = true)

        assertEquals(
            PreloadDecision.Preload(chapterPath = "/next", origin = ContentOrigin.NETWORK),
            policy.decide(request = request),
        )
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `zero content length without transition does not trigger`(kind: MediaKind) {
        val request =
            request(
                kind = kind,
                currentPositionIndex = 9L,
                currentContentLength = 0,
            )

        assertEquals(
            PreloadDecision.Skip(reason = PreloadSkipReason.NOT_NEAR_END),
            policy.decide(request = request),
        )
    }

    @Test
    fun `negative position clamps to start`() {
        val request =
            request(
                kind = MediaKind.NOVEL,
                currentPositionIndex = -5L,
                currentContentLength = 10,
            )

        assertEquals(
            PreloadDecision.Skip(reason = PreloadSkipReason.NOT_NEAR_END),
            policy.decide(request = request),
        )
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `position past content length counts as end`(kind: MediaKind) {
        val request =
            request(
                kind = kind,
                currentPositionIndex = 99L,
                currentContentLength = 10,
                isNextChapterDownloaded = true,
            )

        assertEquals(
            PreloadDecision.Preload(chapterPath = "/next", origin = ContentOrigin.DOWNLOADED),
            policy.decide(request = request),
        )
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `configured trigger percent overrides the default`(kind: MediaKind) {
        val early = PreloadPolicy(triggerPercent = 50)
        val late = PreloadPolicy(triggerPercent = 90)
        val request =
            request(
                kind = kind,
                currentPositionIndex = 5L,
                currentContentLength = 10,
                isNextChapterDownloaded = true,
            )

        assertEquals(
            PreloadDecision.Preload(chapterPath = "/next", origin = ContentOrigin.DOWNLOADED),
            early.decide(request = request),
        )
        assertEquals(
            PreloadDecision.Skip(reason = PreloadSkipReason.NOT_NEAR_END),
            late.decide(request = request),
        )
    }

    @ParameterizedTest
    @ValueSource(booleans = [true, false])
    fun `downloaded next chapter is chosen offline and online`(isOnline: Boolean) {
        val request =
            request(
                kind = MediaKind.MANGA,
                currentPositionIndex = 8L,
                currentContentLength = 10,
                isNextChapterDownloaded = true,
            ).copy(isOnline = isOnline)

        assertEquals(
            PreloadDecision.Preload(chapterPath = "/next", origin = ContentOrigin.DOWNLOADED),
            policy.decide(request = request),
        )
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `network is chosen only when online and not downloaded`(kind: MediaKind) {
        val online =
            request(
                kind = kind,
                currentPositionIndex = 8L,
                currentContentLength = 10,
                isNextChapterDownloaded = false,
            )
        val offline = online.copy(isOnline = false)

        assertEquals(
            PreloadDecision.Preload(chapterPath = "/next", origin = ContentOrigin.NETWORK),
            policy.decide(request = online),
        )
        assertEquals(
            PreloadDecision.Skip(reason = PreloadSkipReason.NO_AVAILABLE_SOURCE),
            policy.decide(request = offline),
        )
    }

    @Test
    fun `invalid trigger percent is rejected`() {
        assertThrows(IllegalArgumentException::class.java) { PreloadPolicy(triggerPercent = -1) }
        assertThrows(IllegalArgumentException::class.java) { PreloadPolicy(triggerPercent = 101) }
    }

    private fun request(
        kind: MediaKind,
        currentPositionIndex: Long = 0L,
        currentContentLength: Int? = 100,
        nextChapterState: ChapterLoadState = ChapterLoadState.NOT_LOADED,
        isNextChapterDownloaded: Boolean = false,
    ): PreloadRequest =
        PreloadRequest(
            nextChapter = sessionChapter(path = "/next", kind = kind),
            currentPositionIndex = currentPositionIndex,
            currentContentLength = currentContentLength,
            nextChapterState = nextChapterState,
            isNextChapterDownloaded = isNextChapterDownloaded,
            isOnline = true,
            isTransitionVisible = false,
        )
}
