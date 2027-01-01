package eu.kanade.tachiyomi.feature.reader.novel.state

internal fun NovelReaderUiState.reduceTools(event: NovelReaderToolEvent): NovelReaderUiState =
    when (event) {
        is NovelSelectionEvent -> reduceSelection(event)
        is NovelHighlightEvent -> reduceHighlights(event)
        is NovelSearchEvent -> reduceSearch(event)
        is NovelContentsEvent -> reduceContents(event)
    }

/** The open search run again on the current chapter, after another chapter opened. */
internal fun NovelReaderUiState.withSearchRefreshed(): NovelReaderUiState {
    val search = tools.search
    val isStale = search.isOpen && search.chapterPath != currentChapterPath

    return if (isStale) {
        withTools {
            copy(
                search =
                    search
                        .searched(query = search.query, chapterPath = currentChapterPath, text = text, offset = 0L),
            )
        }
    } else {
        this
    }
}

private fun NovelReaderUiState.reduceSelection(event: NovelSelectionEvent): NovelReaderUiState =
    when (event) {
        is NovelReaderToolEvent.SelectionStarted -> {
            val text = chapterText(event.chapterPath).orEmpty()
            val selection =
                NovelTextSelection.wordAt(chapterPath = event.chapterPath, text = text, offset = event.offset)

            withTools { copy(selection = selection, editingId = null) }
        }

        is NovelReaderToolEvent.SelectionExtended -> {
            withTools { copy(selection = extendedSelection(event.offset)) }
        }

        NovelReaderToolEvent.SelectionCleared -> {
            withTools { copy(selection = null) }
        }

        // The view model saves the selection and then clears it.
        is NovelReaderToolEvent.HighlightRequested -> {
            this
        }
    }

private fun NovelReaderUiState.reduceHighlights(event: NovelHighlightEvent): NovelReaderUiState =
    when (event) {
        is NovelReaderToolEvent.HighlightsLoaded -> {
            withTools { copy(highlights = event.highlights) }
        }

        is NovelReaderToolEvent.HighlightTapped -> {
            withTools { copy(editingId = event.id, selection = null) }
        }

        is NovelReaderToolEvent.HighlightEdited -> {
            val note = cleanNote(event.note)

            withTools {
                copy(
                    editingId = null,
                    highlights =
                        highlights.map { highlight ->
                            if (highlight.id ==
                                event.id
                            ) {
                                highlight.copy(color = event.color.ordinal, note = note)
                            } else {
                                highlight
                            }
                        },
                )
            }
        }

        is NovelReaderToolEvent.HighlightDeleted -> {
            withTools {
                copy(editingId = null, highlights = highlights.filterNot { highlight -> highlight.id == event.id })
            }
        }

        NovelReaderToolEvent.HighlightEditorDismissed -> {
            withTools { copy(editingId = null) }
        }

        is NovelReaderToolEvent.HighlightOpened -> {
            val highlight = tools.highlights.firstOrNull { record -> record.id == event.id }
            val document = chapters.firstOrNull { chapter -> chapter.path == highlight?.chapterPath }?.document
            val start = highlight?.run { shownIn(document).start } ?: 0

            withTools { copy(sheet = NovelToolSheet.NONE) }
                .jumpedInWindow(chapterPath = highlight?.chapterPath, offset = start.toLong())
        }
    }

private fun NovelReaderUiState.reduceSearch(event: NovelSearchEvent): NovelReaderUiState =
    when (event) {
        is NovelReaderToolEvent.SearchVisibilityChanged -> {
            val search = if (event.isOpen) tools.search.copy(isOpen = true) else NovelSearchState()

            // The search bar takes the place of the top bar.
            withTools { copy(search = search) }.copy(isMenuVisible = isMenuVisible && !event.isOpen)
        }

        is NovelReaderToolEvent.SearchQueryChanged -> {
            val search =
                tools.search
                    .searched(query = event.query, chapterPath = currentChapterPath, text = text, offset = offset)

            withTools { copy(search = search) }.atSearchMatch()
        }

        NovelReaderToolEvent.SearchNext -> {
            withTools { copy(search = search.next()) }.atSearchMatch()
        }

        NovelReaderToolEvent.SearchPrevious -> {
            withTools { copy(search = search.previous()) }.atSearchMatch()
        }

        is NovelReaderToolEvent.SearchResultPicked -> {
            withTools { copy(search = search.copy(index = event.index)) }.atSearchMatch()
        }
    }

private fun NovelReaderUiState.reduceContents(event: NovelContentsEvent): NovelReaderUiState =
    when (event) {
        is NovelReaderToolEvent.ContentsLoaded -> {
            val headings = tools.contents.associate { entry -> entry.chapterPath to entry.heading }

            // The headings come from the loaded text, which the chapters themselves do not know.
            withTools {
                copy(contents = event.contents.map { entry -> entry.copy(heading = headings[entry.chapterPath]) })
            }
        }

        is NovelReaderToolEvent.SheetChanged -> {
            // The list and the highlights take the bars' place.
            withTools { copy(sheet = event.sheet) }
                .copy(isMenuVisible = isMenuVisible && event.sheet == NovelToolSheet.NONE)
        }

        is NovelReaderToolEvent.ContentsEntrySelected -> {
            withTools { copy(sheet = NovelToolSheet.NONE) }.jumpedInWindow(chapterPath = event.chapterPath, offset = 0L)
        }

        is NovelReaderToolEvent.LinkTapped -> {
            followedLink(chapterPath = event.chapterPath, target = event.target)
        }

        is NovelReaderToolEvent.ImageTapped -> {
            withTools { copy(popup = NovelPopup.Image(source = event.source, description = event.description)) }
        }

        is NovelReaderToolEvent.ImageExportRequested -> {
            this
        }

        is NovelReaderToolEvent.ImageExported -> {
            withTools { copy(imageOutcome = event.outcome) }
        }

        NovelReaderToolEvent.ImageOutcomeShown -> {
            withTools { copy(imageOutcome = null) }
        }

        NovelReaderToolEvent.PopupDismissed -> {
            withTools { copy(popup = null) }
        }
    }

internal inline fun NovelReaderUiState.withTools(
    change: NovelTextToolsState.() -> NovelTextToolsState,
): NovelReaderUiState = copy(tools = tools.change())

private fun NovelReaderUiState.chapterText(chapterPath: String): String? =
    chapters.firstOrNull { chapter -> chapter.path == chapterPath }?.text

private fun NovelReaderUiState.extendedSelection(offset: Int): NovelTextSelection? =
    tools.selection?.let { selection ->
        val text = chapterText(selection.chapterPath)

        if (text == null) selection else selection.extendedTo(text = text, offset = offset)
    }

private fun NovelReaderUiState.atSearchMatch(): NovelReaderUiState {
    val match = tools.search.current ?: return this

    return jumpedInWindow(chapterPath = tools.search.chapterPath, offset = match.start.toLong())
}

// A chapter outside the window is opened by the view model instead.
internal fun NovelReaderUiState.jumpedInWindow(
    chapterPath: String?,
    offset: Long,
): NovelReaderUiState =
    if (chapterPath != null && chapters.any { chapter -> chapter.path == chapterPath }) {
        copy(jump = jumpTo(chapterPath = chapterPath, offset = offset))
    } else {
        this
    }
