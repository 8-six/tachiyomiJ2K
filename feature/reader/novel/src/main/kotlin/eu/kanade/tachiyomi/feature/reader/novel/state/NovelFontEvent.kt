package eu.kanade.tachiyomi.feature.reader.novel.state

/** The sheet's imported fonts: the list read at start, a file chosen with the system picker, and removals. */
sealed interface NovelFontEvent : NovelReaderEvent {
    data class FontsLoaded(
        val fonts: List<NovelImportedFont>,
    ) : NovelFontEvent

    data class FontImportRequested(
        val uri: String,
    ) : NovelFontEvent

    /** The chosen file was copied; the text switches to it as J2K does. */
    data class FontImported(
        val font: NovelImportedFont,
    ) : NovelFontEvent

    data class FontImportFailed(
        val problem: NovelFontProblem,
    ) : NovelFontEvent

    data class FontDeleteRequested(
        val name: String,
    ) : NovelFontEvent

    /** The file is gone; text that used it goes back to the bundled font. */
    data class FontDeleted(
        val name: String,
    ) : NovelFontEvent
}

internal fun NovelReaderUiState.reduceFont(event: NovelFontEvent): NovelReaderUiState =
    when (event) {
        is NovelFontEvent.FontsLoaded -> {
            copy(fonts = fonts.copy(fonts = event.fonts))
        }

        is NovelFontEvent.FontImportRequested -> {
            copy(fonts = fonts.copy(problem = null))
        }

        is NovelFontEvent.FontImported -> {
            val list =
                (fonts.fonts.filterNot { font -> font.name == event.font.name } + event.font)
                    .sortedBy { font -> font.displayName.lowercase() }

            copy(
                fonts = NovelFontsState(fonts = list),
                settings = settings.copy(importedFont = event.font.name),
                jump = repositioned(),
            )
        }

        is NovelFontEvent.FontImportFailed -> {
            copy(fonts = fonts.copy(problem = event.problem))
        }

        is NovelFontEvent.FontDeleteRequested -> {
            this
        }

        is NovelFontEvent.FontDeleted -> {
            val isSelected = settings.importedFont == event.name

            copy(
                fonts = fonts.copy(fonts = fonts.fonts.filterNot { font -> font.name == event.name }),
                settings = if (isSelected) settings.copy(importedFont = null) else settings,
                jump = if (isSelected) repositioned() else jump,
            )
        }
    }
