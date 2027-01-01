package eu.kanade.tachiyomi.feature.reader.manga.state

import eu.kanade.tachiyomi.feature.reader.shared.TransitionSide

private val notHandled = ReaderKeyResult(isHandled = false)

/** J2K's tap zones for the current reading mode, with the configured inversion. */
fun MangaReaderUiState.tapAction(
    x: Float,
    y: Float,
): ReaderAction {
    val mode = readingMode
    val navigation =
        TapNavigation.forMode(
            navigationMode = if (mode.isPaged) settings.pagerNavigation else settings.webtoonNavigation,
            readingMode = mode,
        )
    val invert = if (mode.isPaged) settings.pagerInvert else settings.webtoonInvert

    return when (navigation.regionAt(x = x, y = y, invert = invert)) {
        TapRegion.MENU -> ReaderAction.TOGGLE_MENU
        TapRegion.PREVIOUS -> ReaderAction.PREVIOUS
        TapRegion.NEXT -> ReaderAction.NEXT
        TapRegion.LEFT -> ReaderAction.LEFT
        TapRegion.RIGHT -> ReaderAction.RIGHT
    }
}

/**
 * J2K's key map: volume keys only when enabled and the menu is hidden, arrows give way to focus navigation while the
 * menu is shown, and a held key turns one page in paged modes but keeps scrolling a long strip.
 */
fun MangaReaderUiState.keyResult(
    key: ReaderKey,
    isDown: Boolean,
    isRepeat: Boolean,
): ReaderKeyResult =
    when {
        pages.isEmpty() -> {
            notHandled
        }

        key == ReaderKey.VOLUME_UP || key == ReaderKey.VOLUME_DOWN -> {
            volumeKeyResult(
                key,
                isInitial = isDown && !isRepeat,
            )
        }

        else -> {
            directionKeyResult(key = key, isDown = isDown, isRepeat = isRepeat)
        }
    }

private fun MangaReaderUiState.volumeKeyResult(
    key: ReaderKey,
    isInitial: Boolean,
): ReaderKeyResult {
    val isDownKey = key == ReaderKey.VOLUME_DOWN
    val isForward = isDownKey != settings.isVolumeKeysInverted
    val action = if (isForward) ReaderAction.NEXT else ReaderAction.PREVIOUS

    return when {
        !settings.isVolumeKeysEnabled || isMenuVisible -> notHandled
        isInitial -> ReaderKeyResult(isHandled = true, action = action)
        else -> ReaderKeyResult(isHandled = true)
    }
}

private fun MangaReaderUiState.directionKeyResult(
    key: ReaderKey,
    isDown: Boolean,
    isRepeat: Boolean,
): ReaderKeyResult {
    val isArrow = key in arrowKeys
    val isScrollKey = key in scrollKeys
    // A long strip scrolls for as long as up, down or page keys are held; every other action fires once per press.
    val isHeldScroll = isScrollKey && !readingMode.isPaged
    val isActing = isDown && (!isRepeat || isHeldScroll)

    return when {
        isArrow && isMenuVisible -> notHandled
        isActing -> ReaderKeyResult(isHandled = true, action = keyAction(key))
        else -> ReaderKeyResult(isHandled = true)
    }
}

private val arrowKeys = setOf(ReaderKey.DPAD_LEFT, ReaderKey.DPAD_RIGHT, ReaderKey.DPAD_UP, ReaderKey.DPAD_DOWN)

private val scrollKeys = setOf(ReaderKey.DPAD_UP, ReaderKey.DPAD_DOWN, ReaderKey.PAGE_UP, ReaderKey.PAGE_DOWN)

private fun MangaReaderUiState.keyAction(key: ReaderKey): ReaderAction =
    when (key) {
        ReaderKey.DPAD_LEFT -> ReaderAction.LEFT
        ReaderKey.DPAD_RIGHT -> ReaderAction.RIGHT
        ReaderKey.SHOULDER_LEFT -> if (readingMode.isPaged) ReaderAction.LEFT else ReaderAction.PREVIOUS
        ReaderKey.SHOULDER_RIGHT -> if (readingMode.isPaged) ReaderAction.RIGHT else ReaderAction.NEXT
        ReaderKey.VOLUME_UP, ReaderKey.DPAD_UP, ReaderKey.PAGE_UP, ReaderKey.PREVIOUS_PAGE -> ReaderAction.PREVIOUS
        ReaderKey.VOLUME_DOWN, ReaderKey.DPAD_DOWN, ReaderKey.PAGE_DOWN, ReaderKey.NEXT_PAGE -> ReaderAction.NEXT
        ReaderKey.NEXT_CHAPTER -> ReaderAction.NEXT_CHAPTER
        ReaderKey.PREVIOUS_CHAPTER -> ReaderAction.PREVIOUS_CHAPTER
        ReaderKey.LEFT_CHAPTER -> ReaderAction.LEFT_CHAPTER
        ReaderKey.RIGHT_CHAPTER -> ReaderAction.RIGHT_CHAPTER
        ReaderKey.MENU -> ReaderAction.TOGGLE_MENU
    }

/** Where [action] leads: a pager item, a long strip scroll, a chapter change, or nowhere at either end. */
fun MangaReaderUiState.navigationTarget(action: ReaderAction): NavigationTarget {
    val isRightToLeft = readingMode == ReadingMode.RIGHT_TO_LEFT

    return when (action) {
        ReaderAction.TOGGLE_MENU -> NavigationTarget.ToggleMenu
        ReaderAction.NEXT -> pageStep(step = 1)
        ReaderAction.PREVIOUS -> pageStep(step = -1)
        ReaderAction.LEFT -> pageStep(step = if (isRightToLeft) 1 else -1)
        ReaderAction.RIGHT -> pageStep(step = if (isRightToLeft) -1 else 1)
        ReaderAction.NEXT_CHAPTER -> chapterTarget(isNext = true)
        ReaderAction.PREVIOUS_CHAPTER -> chapterTarget(isNext = false)
        ReaderAction.LEFT_CHAPTER -> chapterTarget(isNext = isRightToLeft)
        ReaderAction.RIGHT_CHAPTER -> chapterTarget(isNext = !isRightToLeft)
    }
}

/** The side of the screen the page turn of [action] comes from: -1 left, 1 right, 0 when it turns no page. */
fun MangaReaderUiState.turnSide(action: ReaderAction): Int {
    val next = if (readingMode == ReadingMode.RIGHT_TO_LEFT) -1 else 1

    return when (action) {
        ReaderAction.NEXT -> next

        ReaderAction.PREVIOUS -> -next

        ReaderAction.LEFT -> -1

        ReaderAction.RIGHT -> 1

        ReaderAction.TOGGLE_MENU,
        ReaderAction.NEXT_CHAPTER,
        ReaderAction.PREVIOUS_CHAPTER,
        ReaderAction.LEFT_CHAPTER,
        ReaderAction.RIGHT_CHAPTER,
        -> 0
    }
}

private fun MangaReaderUiState.pageStep(step: Int): NavigationTarget {
    // A turn asked for while another still runs goes on from where that one is heading, as in J2K.
    val target = (turningTo ?: currentItem) + step

    return when {
        pages.isEmpty() -> NavigationTarget.None
        !readingMode.isPaged -> NavigationTarget.Scroll(direction = step)
        target > lastItem -> chapterTarget(isNext = true)
        target < 0 && hasPreviousChapter -> NavigationTarget.PreviousChapterEnd
        target < 0 -> NavigationTarget.None
        else -> NavigationTarget.Item(index = target)
    }
}

private fun MangaReaderUiState.chapterTarget(isNext: Boolean): NavigationTarget =
    when {
        isNext && hasNextChapter -> NavigationTarget.NextChapter
        !isNext && hasPreviousChapter -> NavigationTarget.PreviousChapter
        else -> NavigationTarget.None
    }

/** What the viewer reports when it settles on [item]: a transition at either end, a page in between. */
fun MangaReaderUiState.itemShownEvent(item: Int): MangaReaderEvent =
    when {
        item <= 0 -> MangaReaderEvent.TransitionShown(TransitionSide.PREVIOUS)
        item >= lastItem -> MangaReaderEvent.TransitionShown(TransitionSide.NEXT)
        else -> viewerPages[item - 1].let { shown -> MangaReaderEvent.PageShown(index = shown.page, side = shown.side) }
    }

/** The pages a long strip shows between [firstItem] and [lastItem], or null when it shows only transitions. */
fun MangaReaderUiState.visiblePagesEvent(
    firstItem: Int,
    lastItem: Int,
): MangaReaderEvent.VisiblePagesChanged? {
    // Items and pages differ once a wide page is split into two items.
    val items = viewerPages
    val first = items.getOrNull(maxOf(a = firstItem, b = 1) - 1)?.page ?: Int.MAX_VALUE
    val last = items.getOrNull(minOf(a = lastItem, b = items.size) - 1)?.page ?: -1

    return if (pages.isEmpty() ||
        last < first
    ) {
        null
    } else {
        MangaReaderEvent.VisiblePagesChanged(first = first, last = last)
    }
}
