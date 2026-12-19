package eu.kanade.tachiyomi.feature.reader.novel.state

import eu.kanade.tachiyomi.core.novel.document.LinkTarget

/**
 * A note link shows its footnote, an anchor jumps to it in the tapped chapter or another loaded one, a link to another
 * chapter of the book jumps there when it is loaded (the view model opens it otherwise), and a link out of the book
 * asks before it opens. An anchor in no loaded chapter is ignored.
 */
internal fun NovelReaderUiState.followedLink(
    chapterPath: String,
    target: LinkTarget,
): NovelReaderUiState =
    when (target) {
        is LinkTarget.External, is LinkTarget.Relative -> {
            val destination = linkDestination(chapterPath, target)

            when {
                destination != null -> {
                    jumpedTo(destination)
                }

                target is LinkTarget.External -> {
                    withTools { copy(popup = NovelPopup.ExternalLink(target.url), selection = null) }
                }

                else -> {
                    this
                }
            }
        }

        is LinkTarget.Anchor -> {
            val footnote = chapters.firstOrNull { chapter -> chapter.path == chapterPath }?.footnote(target.id)
            val anchored =
                chapters
                    .sortedByDescending { chapter -> chapter.path == chapterPath }
                    .firstNotNullOfOrNull { chapter ->
                        chapter.anchor(target.id)?.let { offset -> chapter.path to offset }
                    }

            when {
                footnote != null -> withTools { copy(popup = NovelPopup.Footnote(footnote), selection = null) }
                anchored != null -> jumpedInWindow(chapterPath = anchored.first, offset = anchored.second.toLong())
                else -> this
            }
        }
    }

/** The chapter of the contents that [target], tapped in [chapterPath], leads to. */
internal fun NovelReaderUiState.linkDestination(
    chapterPath: String,
    target: LinkTarget,
): NovelLinkDestination? =
    linkDestination(
        fromChapterPath = chapterPath,
        target = target,
        chapterPaths = tools.contents.map { entry -> entry.chapterPath } + chapters.map { chapter -> chapter.path },
    )

// A chapter outside the window is left to the view model, which opens it at the anchor.
private fun NovelReaderUiState.jumpedTo(destination: NovelLinkDestination): NovelReaderUiState {
    val chapter = chapters.firstOrNull { loaded -> loaded.path == destination.chapterPath }
    val offset = destination.anchor?.let { anchor -> chapter?.anchor(anchor) } ?: 0

    return jumpedInWindow(chapterPath = chapter?.path, offset = offset.toLong())
}

private fun NovelChapterText.footnote(id: String): String? = document?.run { footnotes[id] }

internal fun NovelChapterText.anchor(id: String): Int? = document?.run { anchors[id] }
