package eu.kanade.tachiyomi.domain.session

import eu.kanade.tachiyomi.core.domain.Chapter

fun PreloadPolicy.decide(request: PreloadRequest): PreloadDecision =
    request.nextChapter
        ?.let { chapter -> decideForChapter(chapter = chapter, request = request) }
        ?: PreloadDecision.Skip(reason = PreloadSkipReason.NO_NEXT_CHAPTER)

private fun PreloadPolicy.decideForChapter(
    chapter: Chapter,
    request: PreloadRequest,
): PreloadDecision =
    when (request.nextChapterState) {
        ChapterLoadState.LOADED -> {
            PreloadDecision.Skip(reason = PreloadSkipReason.ALREADY_LOADED)
        }

        ChapterLoadState.LOADING -> {
            PreloadDecision.Skip(reason = PreloadSkipReason.IS_LOADING)
        }

        ChapterLoadState.NOT_LOADED, ChapterLoadState.FAILED -> {
            decideWhenLoadable(chapter = chapter, request = request)
        }
    }

private fun PreloadPolicy.decideWhenLoadable(
    chapter: Chapter,
    request: PreloadRequest,
): PreloadDecision =
    if (isNearEnd(request = request)) {
        decideSource(chapter = chapter, request = request)
    } else {
        PreloadDecision.Skip(reason = PreloadSkipReason.NOT_NEAR_END)
    }

private fun PreloadPolicy.decideSource(
    chapter: Chapter,
    request: PreloadRequest,
): PreloadDecision =
    when (
        val source =
            selectChapterSource(
                chapterPath = chapter.path,
                isDownloaded = request.isNextChapterDownloaded,
                isOnline = request.isOnline,
            )
    ) {
        is ChapterSourceDecision.Selected -> {
            PreloadDecision.Preload(chapterPath = chapter.path, origin = source.origin)
        }

        is ChapterSourceDecision.Failed -> {
            PreloadDecision.Skip(reason = PreloadSkipReason.NO_AVAILABLE_SOURCE)
        }
    }

private fun PreloadPolicy.isNearEnd(request: PreloadRequest): Boolean =
    request.isTransitionVisible || isAtTriggerPercent(request = request)

private fun PreloadPolicy.isAtTriggerPercent(request: PreloadRequest): Boolean =
    request.currentContentLength
        ?.takeIf { length -> length > 0 }
        ?.let { length ->
            val position =
                request.currentPositionIndex.coerceIn(
                    minimumValue = 0L,
                    maximumValue = length.toLong(),
                )

            position * PreloadPolicy.PERCENT_MAX >= triggerPercent.toLong() * length
        } == true
