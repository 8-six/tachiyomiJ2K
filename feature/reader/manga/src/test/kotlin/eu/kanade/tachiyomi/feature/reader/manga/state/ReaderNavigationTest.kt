package eu.kanade.tachiyomi.feature.reader.manga.state

import eu.kanade.tachiyomi.core.preferences.TappingInvertMode
import eu.kanade.tachiyomi.feature.reader.shared.TransitionSide
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ReaderNavigationTest {
    private val state =
        MangaReaderUiState(
            isLoading = false,
            pages = listOf("1", "2", "3"),
            currentPage = 1,
            hasPreviousChapter = true,
            hasNextChapter = true,
        )

    private fun MangaReaderUiState.inMode(mode: ReadingMode): MangaReaderUiState = copy(viewerFlags = mode.flagValue)

    @Test
    fun `default tap zones follow the reading mode`() {
        val rtl = state.inMode(ReadingMode.RIGHT_TO_LEFT)
        val vertical = state.inMode(ReadingMode.VERTICAL)

        assertEquals(ReaderAction.LEFT, rtl.tapAction(x = 0.1f, y = 0.5f))
        assertEquals(ReaderAction.RIGHT, rtl.tapAction(x = 0.9f, y = 0.5f))
        assertEquals(ReaderAction.TOGGLE_MENU, rtl.tapAction(x = 0.5f, y = 0.1f))
        assertEquals(ReaderAction.PREVIOUS, vertical.tapAction(x = 0.5f, y = 0.1f))
        assertEquals(ReaderAction.NEXT, vertical.tapAction(x = 0.5f, y = 0.9f))
        assertEquals(ReaderAction.TOGGLE_MENU, vertical.tapAction(x = 0.5f, y = 0.5f))
    }

    @Test
    fun `configured tap zones, inversion and disabled taps`() {
        val kindlish = state.copy(settings = MangaReaderSettings(pagerNavigation = 2))
        val inverted =
            state.copy(settings = MangaReaderSettings(pagerNavigation = 4, pagerInvert = TappingInvertMode.HORIZONTAL))
        val edge = state.inMode(ReadingMode.WEBTOON).copy(settings = MangaReaderSettings(webtoonNavigation = 3))
        val disabled = state.copy(settings = MangaReaderSettings(pagerNavigation = 5))

        assertEquals(ReaderAction.TOGGLE_MENU, kindlish.tapAction(x = 0.5f, y = 0.1f))
        assertEquals(ReaderAction.PREVIOUS, kindlish.tapAction(x = 0.1f, y = 0.5f))
        assertEquals(ReaderAction.NEXT, kindlish.tapAction(x = 0.5f, y = 0.5f))
        assertEquals(ReaderAction.RIGHT, inverted.tapAction(x = 0.1f, y = 0.5f))
        assertEquals(ReaderAction.NEXT, edge.tapAction(x = 0.1f, y = 0.5f))
        assertEquals(ReaderAction.PREVIOUS, edge.tapAction(x = 0.5f, y = 0.9f))
        assertEquals(ReaderAction.TOGGLE_MENU, disabled.tapAction(x = 0.1f, y = 0.5f))
    }

    @Test
    fun `left and right follow the page direction and the ends lead to chapters`() {
        val rtl = state.inMode(ReadingMode.RIGHT_TO_LEFT)
        val ltr = state.inMode(ReadingMode.LEFT_TO_RIGHT)
        val first = ltr.copy(shownTransition = TransitionSide.PREVIOUS)
        val last = ltr.copy(shownTransition = TransitionSide.NEXT, hasNextChapter = false)

        assertEquals(NavigationTarget.Item(3), rtl.navigationTarget(ReaderAction.LEFT))
        assertEquals(NavigationTarget.Item(1), rtl.navigationTarget(ReaderAction.RIGHT))
        assertEquals(NavigationTarget.Item(1), ltr.navigationTarget(ReaderAction.LEFT))
        assertEquals(NavigationTarget.NextChapter, rtl.navigationTarget(ReaderAction.LEFT_CHAPTER))
        assertEquals(NavigationTarget.PreviousChapter, ltr.navigationTarget(ReaderAction.LEFT_CHAPTER))
        assertEquals(NavigationTarget.PreviousChapterEnd, first.navigationTarget(ReaderAction.PREVIOUS))
        assertEquals(NavigationTarget.None, last.navigationTarget(ReaderAction.NEXT))
        assertEquals(NavigationTarget.ToggleMenu, ltr.navigationTarget(ReaderAction.TOGGLE_MENU))
        assertEquals(NavigationTarget.Scroll(1), state.inMode(ReadingMode.WEBTOON).navigationTarget(ReaderAction.NEXT))
        assertEquals(NavigationTarget.None, MangaReaderUiState().navigationTarget(ReaderAction.NEXT))
    }

    @Test
    fun `volume keys only act when enabled, with the menu hidden, and can be inverted`() {
        val enabled = state.copy(settings = MangaReaderSettings(isVolumeKeysEnabled = true))
        val inverted =
            state.copy(settings = MangaReaderSettings(isVolumeKeysEnabled = true, isVolumeKeysInverted = true))

        assertEquals(
            ReaderKeyResult(isHandled = false),
            state.keyResult(ReaderKey.VOLUME_DOWN, isDown = true, isRepeat = false),
        )
        assertEquals(
            ReaderKeyResult(isHandled = true, action = ReaderAction.NEXT),
            enabled.keyResult(ReaderKey.VOLUME_DOWN, isDown = true, isRepeat = false),
        )
        assertEquals(
            ReaderKeyResult(isHandled = true, action = ReaderAction.NEXT),
            inverted.keyResult(ReaderKey.VOLUME_UP, isDown = true, isRepeat = false),
        )
        assertEquals(
            ReaderKeyResult(isHandled = true),
            enabled.keyResult(ReaderKey.VOLUME_DOWN, isDown = false, isRepeat = false),
        )
        assertEquals(
            ReaderKeyResult(isHandled = false),
            enabled.copy(isMenuVisible = true).keyResult(ReaderKey.VOLUME_DOWN, isDown = true, isRepeat = false),
        )
    }

    @Test
    fun `held keys repeat only in a long strip and arrows yield to the menu`() {
        val strip = state.inMode(ReadingMode.WEBTOON)

        assertEquals(
            ReaderKeyResult(isHandled = true),
            state.keyResult(ReaderKey.DPAD_DOWN, isDown = true, isRepeat = true),
        )
        assertEquals(
            ReaderKeyResult(isHandled = true, action = ReaderAction.NEXT),
            strip.keyResult(ReaderKey.DPAD_DOWN, isDown = true, isRepeat = true),
        )
        assertEquals(
            ReaderKeyResult(isHandled = false),
            state.copy(isMenuVisible = true).keyResult(ReaderKey.DPAD_LEFT, isDown = true, isRepeat = false),
        )
        assertEquals(
            ReaderKeyResult(isHandled = true, action = ReaderAction.TOGGLE_MENU),
            state.keyResult(ReaderKey.MENU, isDown = true, isRepeat = false),
        )
        assertEquals(
            ReaderKeyResult(isHandled = true, action = ReaderAction.LEFT),
            state.keyResult(ReaderKey.SHOULDER_LEFT, isDown = true, isRepeat = false),
        )
        assertEquals(
            ReaderKeyResult(isHandled = true, action = ReaderAction.PREVIOUS),
            strip.keyResult(ReaderKey.SHOULDER_LEFT, isDown = true, isRepeat = false),
        )
        assertEquals(
            ReaderKeyResult(isHandled = false),
            MangaReaderUiState().keyResult(ReaderKey.MENU, isDown = true, isRepeat = false),
        )
    }

    @Test
    fun `viewer items map to transitions and pages`() {
        assertEquals(MangaReaderEvent.TransitionShown(TransitionSide.PREVIOUS), state.itemShownEvent(0))
        assertEquals(MangaReaderEvent.PageShown(2), state.itemShownEvent(3))
        assertEquals(MangaReaderEvent.TransitionShown(TransitionSide.NEXT), state.itemShownEvent(4))
        assertEquals(
            MangaReaderEvent.VisiblePagesChanged(first = 0, last = 2),
            state.visiblePagesEvent(firstItem = 0, lastItem = 4),
        )
        assertEquals(
            MangaReaderEvent.VisiblePagesChanged(first = 1, last = 1),
            state.visiblePagesEvent(firstItem = 2, lastItem = 2),
        )
        assertNull(state.visiblePagesEvent(firstItem = 4, lastItem = 4))
    }

    @Test
    fun `both halves of a split page are steps of their own in each direction`() {
        val split =
            state.inMode(ReadingMode.LEFT_TO_RIGHT).copy(
                settings = MangaReaderSettings(isWidePageSplit = true),
                widePages = setOf(1),
            )
        val firstHalf = split.reduce(split.itemShownEvent(2))
        val secondHalf = split.reduce(split.itemShownEvent(3))

        assertEquals(2, firstHalf.currentItem)
        assertEquals(NavigationTarget.Item(3), firstHalf.navigationTarget(ReaderAction.NEXT))
        assertEquals(3, secondHalf.currentItem)
        assertEquals(1, secondHalf.currentPage)
        assertEquals(NavigationTarget.Item(4), secondHalf.navigationTarget(ReaderAction.NEXT))
        assertEquals(NavigationTarget.Item(2), secondHalf.navigationTarget(ReaderAction.PREVIOUS))
    }

    @Test
    fun `a viewer item keeps its key when a page before it splits`() {
        val before =
            state.inMode(ReadingMode.LEFT_TO_RIGHT).copy(settings = MangaReaderSettings(isWidePageSplit = true))
        val after = before.copy(widePages = setOf(0))

        assertEquals(before.viewerPages.itemKey(2), after.viewerPages.itemKey(3))
        assertEquals(before.viewerPages.itemKey(before.lastItem), after.viewerPages.itemKey(after.lastItem))
    }
}
