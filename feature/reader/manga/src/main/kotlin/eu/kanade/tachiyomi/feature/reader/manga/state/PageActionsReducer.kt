package eu.kanade.tachiyomi.feature.reader.manga.state

internal fun MangaReaderUiState.reducePageAction(event: MangaReaderPageEvent): MangaReaderUiState =
    when (event) {
        is MangaReaderEvent.PageLongPressed -> {
            // J2K reacts to a long press only while the menu shows or the setting allows it, and acts on loaded pages.
            val isAllowed = isMenuVisible || settings.isLongTapEnabled
            val second = event.pages.second?.takeIf { page -> page in pageImages }

            if (isAllowed && event.pages.page in pageImages) {
                withPageActions { it.copy(sheet = event.pages.copy(second = second)) }
            } else {
                this
            }
        }

        is MangaReaderEvent.PageActionChosen -> {
            val target = pageActions.sheet?.run { pagesOf(event.action.target).firstOrNull() }
            val isCover = event.action.kind == PageActionKind.SET_COVER

            withPageActions { it.copy(sheet = null, coverPage = if (isCover) target else it.coverPage) }
        }

        MangaReaderEvent.PageActionsDismissed -> {
            withPageActions { it.copy(sheet = null) }
        }

        MangaReaderEvent.CoverConfirmed,
        MangaReaderEvent.CoverPromptDismissed,
        -> {
            withPageActions { it.copy(coverPage = null) }
        }

        is MangaReaderEvent.PageActionFinished -> {
            withPageActions { it.copy(message = event.message) }
        }

        MangaReaderEvent.PageActionMessageShown -> {
            withPageActions { it.copy(message = null) }
        }

        is MangaReaderEvent.PageShareReady -> {
            withPageActions { it.copy(share = event.share) }
        }

        MangaReaderEvent.PageShareHandled -> {
            withPageActions { it.copy(share = null) }
        }
    }

private inline fun MangaReaderUiState.withPageActions(
    change: (PageActionsState) -> PageActionsState,
): MangaReaderUiState = copy(pageActions = change(pageActions))
