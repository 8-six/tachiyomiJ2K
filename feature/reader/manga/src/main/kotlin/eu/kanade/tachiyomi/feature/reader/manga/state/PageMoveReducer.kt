package eu.kanade.tachiyomi.feature.reader.manga.state

internal fun MangaReaderUiState.showPage(
    index: Int,
    side: PageSide?,
): MangaReaderUiState {
    if (pages.isEmpty()) return this

    val page = index.coerceIn(minimumValue = 0, maximumValue = pages.lastIndex)
    val shown = copy(currentPage = page, currentSide = side, shownTransition = null).stoppedFrom(this)

    return if (page != currentPage) shown.withPageChangeFlash() else shown
}

/**
 * A turned page hides the menu, as in J2K, while the slider that picks pages is a part of it. Dragging the slider asks
 * for the next page before the last one is reported, so its moves end only at their own item.
 */
internal fun MangaReaderUiState.stoppedFrom(before: MangaReaderUiState): MangaReaderUiState {
    val isSliding = turningTo != null && (move as? ReaderMove.ToItem)?.isMenuKept == true
    val isTurned = readingMode.isPaged && currentItem != before.currentItem

    return copy(
        turningTo = turningTo.takeIf { item -> isSliding && item != currentItem },
        isMenuVisible = isMenuVisible && (isSliding || !isTurned),
    )
}

internal fun MangaReaderUiState.selectPage(page: Int): MangaReaderUiState =
    if (pages.isEmpty()) {
        this
    } else {
        withMove(
            item = itemOfPage(page.coerceIn(minimumValue = 0, maximumValue = pages.lastIndex)),
            isAnimated = false,
            isMenuKept = true,
        )
    }

internal fun MangaReaderUiState.applyTarget(target: NavigationTarget): MangaReaderUiState =
    when (target) {
        NavigationTarget.ToggleMenu -> {
            copy(isMenuVisible = !isMenuVisible)
        }

        is NavigationTarget.Item -> {
            withMove(item = target.index, isAnimated = settings.isPageTransitionAnimated)
        }

        is NavigationTarget.Scroll -> {
            copy(
                move =
                    ReaderMove.Scroll(
                        id = nextMoveId(),
                        direction = target.direction,
                        isAnimated = settings.isPageTransitionAnimated,
                    ),
            )
        }

        NavigationTarget.None,
        NavigationTarget.NextChapter,
        NavigationTarget.PreviousChapter,
        NavigationTarget.PreviousChapterEnd,
        -> {
            this
        }
    }

private fun MangaReaderUiState.withMove(
    item: Int,
    isAnimated: Boolean,
    isMenuKept: Boolean = false,
): MangaReaderUiState =
    copy(
        move = ReaderMove.ToItem(id = nextMoveId(), item = item, isAnimated = isAnimated, isMenuKept = isMenuKept),
        turningTo = item.takeIf { readingMode.isPaged },
    )

private fun MangaReaderUiState.nextMoveId(): Long = (move?.id ?: 0L) + 1L
