package eu.kanade.tachiyomi.feature.reader.novel.state

import eu.kanade.tachiyomi.core.novel.document.LinkTarget

/**
 * A note link shows its footnote, an anchor jumps to it in the tapped chapter or another loaded one, and a link out of
 * the book asks before it opens. An anchor in no loaded chapter is ignored.
 */
internal fun NovelReaderUiState.followedLink(
    chapterPath: String,
    target: LinkTarget,
): NovelReaderUiState =
    when (target) {
        is LinkTarget.External -> {
            withTools { copy(popup = NovelPopup.ExternalLink(target.url), selection = null) }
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

private fun NovelChapterText.footnote(id: String): String? = document?.run { footnotes[id] }

private fun NovelChapterText.anchor(id: String): Int? = document?.run { anchors[id] }
