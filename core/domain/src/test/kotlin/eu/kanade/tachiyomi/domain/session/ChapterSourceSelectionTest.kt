package eu.kanade.tachiyomi.domain.session

import eu.kanade.tachiyomi.core.domain.MediaKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ChapterSourceSelectionTest {
    @Test
    fun `downloaded source is preferred over network`() {
        val online = selectChapterSource(chapterPath = "/c", isDownloaded = true, isOnline = true)
        val offline = selectChapterSource(chapterPath = "/c", isDownloaded = true, isOnline = false)

        assertEquals(ChapterSourceDecision.Selected(origin = ContentOrigin.DOWNLOADED), online)
        assertEquals(ChapterSourceDecision.Selected(origin = ContentOrigin.DOWNLOADED), offline)
    }

    @Test
    fun `network is selected when not downloaded and online`() {
        val result = selectChapterSource(chapterPath = "/c", isDownloaded = false, isOnline = true)

        assertEquals(ChapterSourceDecision.Selected(origin = ContentOrigin.NETWORK), result)
    }

    @Test
    fun `missing downloaded source offline fails as a value`() {
        val result = selectChapterSource(chapterPath = "/c", isDownloaded = false, isOnline = false)

        assertEquals(
            ChapterSourceDecision.Failed(
                failure = ChapterLoadFailure.NoSourceAvailable(chapterPath = "/c"),
            ),
            result,
        )
    }

    @Test
    fun `loader reads downloaded content without touching network`() {
        var networkCalls = 0
        val result =
            loadPreferredChapterContent(
                chapterPath = "/c",
                isDownloaded = true,
                isOnline = true,
                readDownloaded = { ChapterLoadResult.Loaded(content = "pages", origin = ContentOrigin.DOWNLOADED) },
                readNetwork = {
                    networkCalls++

                    ChapterLoadResult.Loaded(content = "network", origin = ContentOrigin.NETWORK)
                },
            )

        assertEquals(
            ChapterLoadResult.Loaded(content = "pages", origin = ContentOrigin.DOWNLOADED),
            result,
        )
        assertEquals(0, networkCalls)
    }

    @Test
    fun `loader uses network when downloaded content is absent`() {
        var downloadCalls = 0
        val result =
            loadPreferredChapterContent(
                chapterPath = "/c",
                isDownloaded = false,
                isOnline = true,
                readDownloaded = {
                    downloadCalls++

                    ChapterLoadResult.Loaded(content = "pages", origin = ContentOrigin.DOWNLOADED)
                },
                readNetwork = { ChapterLoadResult.Loaded(content = "network", origin = ContentOrigin.NETWORK) },
            )

        assertEquals(
            ChapterLoadResult.Loaded(content = "network", origin = ContentOrigin.NETWORK),
            result,
        )
        assertEquals(0, downloadCalls)
    }

    @Test
    fun `loader returns unavailable failure without reading either source`() {
        var downloadCalls = 0
        var networkCalls = 0
        val result =
            loadPreferredChapterContent(
                chapterPath = "/c",
                isDownloaded = false,
                isOnline = false,
                readDownloaded = {
                    downloadCalls++

                    ChapterLoadResult.Failed(failure = ChapterLoadFailure.EmptyContent(chapterPath = "/c"))
                },
                readNetwork = {
                    networkCalls++

                    ChapterLoadResult
                        .Failed(failure = ChapterLoadFailure.NetworkFailure(chapterPath = "/c", reason = "offline"))
                },
            )

        assertEquals(
            ChapterLoadResult.Failed(
                failure = ChapterLoadFailure.NoSourceAvailable(chapterPath = "/c"),
            ),
            result,
        )
        assertEquals(0, downloadCalls)
        assertEquals(0, networkCalls)
    }

    @Test
    fun `corrupted downloaded content fails without network fallback`() {
        var networkCalls = 0
        val failure =
            ChapterLoadFailure.CorruptedContent(
                chapterPath = "/c",
                reason = "missing pages",
            )
        val result =
            loadPreferredChapterContent(
                chapterPath = "/c",
                isDownloaded = true,
                isOnline = true,
                readDownloaded = { ChapterLoadResult.Failed(failure = failure) },
                readNetwork = {
                    networkCalls++

                    ChapterLoadResult.Loaded(content = "network", origin = ContentOrigin.NETWORK)
                },
            )

        assertEquals(ChapterLoadResult.Failed(failure = failure), result)
        assertEquals(0, networkCalls)
    }

    @Test
    fun `network and format failures stay values`() {
        val networkFailure = ChapterLoadFailure.NetworkFailure(chapterPath = "/c", reason = "timeout")
        val networkResult =
            loadPreferredChapterContent(
                chapterPath = "/c",
                isDownloaded = false,
                isOnline = true,
                readDownloaded = { error("downloaded source must not be read") },
                readNetwork = { ChapterLoadResult.Failed(failure = networkFailure) },
            )
        val formatFailure =
            ChapterLoadFailure.FormatMismatch(
                chapterPath = "/c",
                expected = MediaKind.MANGA,
                actual = MediaKind.NOVEL,
            )

        assertEquals(ChapterLoadResult.Failed(failure = networkFailure), networkResult)
        assertEquals(
            ChapterLoadResult.Failed(failure = formatFailure),
            ChapterLoadResult.Failed(failure = formatFailure),
        )
        assertEquals(
            formatFailure,
            ChapterLoadFailure.FormatMismatch(
                chapterPath = "/c",
                expected = MediaKind.MANGA,
                actual = MediaKind.NOVEL,
            ),
        )
    }
}
