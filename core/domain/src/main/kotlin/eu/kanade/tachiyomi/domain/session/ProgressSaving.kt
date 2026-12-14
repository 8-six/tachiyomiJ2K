package eu.kanade.tachiyomi.domain.session

fun ProgressSavePolicy.decide(request: ProgressSaveRequest): ProgressSaveDecision {
    require(request.elapsedSinceLastSaveMillis >= 0) {
        "elapsedSinceLastSaveMillis must be >= 0, was ${request.elapsedSinceLastSaveMillis}"
    }

    val failure = validateProgressRequest(request = request)

    return when {
        failure != null -> {
            ProgressSaveDecision.Invalid(failure = failure)
        }

        request.saved.isRead -> {
            ProgressSaveDecision.Skip(reason = ProgressSkipReason.ALREADY_READ)
        }

        request.candidate.position.index < request.saved.position.index -> {
            regressedDecision(request = request)
        }

        request.candidate.position.index == request.saved.position.index -> {
            unchangedDecision(request = request)
        }

        isFinished(request = request) || request.isForced -> {
            ProgressSaveDecision.Save(
                progress = request.candidate.copy(isRead = isFinished(request = request)),
            )
        }

        request.elapsedSinceLastSaveMillis >= debounceMillis ||
            request.candidate.position.index - request.saved.position.index >= minimumPositionDelta -> {
            ProgressSaveDecision.Save(progress = request.candidate.copy(isRead = false))
        }

        else -> {
            ProgressSaveDecision.Skip(reason = ProgressSkipReason.BELOW_THRESHOLD)
        }
    }
}

private fun validateProgressRequest(request: ProgressSaveRequest): SessionFailure? {
    val saved = request.saved
    val candidate = request.candidate

    return when {
        saved.chapterPath != candidate.chapterPath -> {
            SessionFailure.ChapterPathMismatch(
                expectedPath = saved.chapterPath,
                actualPath = candidate.chapterPath,
            )
        }

        mediaKindOf(position = saved.position) != request.kind -> {
            SessionFailure.PositionFormatMismatch(
                chapterPath = saved.chapterPath,
                expected = request.kind,
                actual = mediaKindOf(position = saved.position),
            )
        }

        mediaKindOf(position = candidate.position) != request.kind -> {
            SessionFailure.PositionFormatMismatch(
                chapterPath = candidate.chapterPath,
                expected = request.kind,
                actual = mediaKindOf(position = candidate.position),
            )
        }

        else -> {
            null
        }
    }
}

private fun isFinished(request: ProgressSaveRequest): Boolean = request.isAtChapterEnd || request.candidate.isRead

private fun regressedDecision(request: ProgressSaveRequest): ProgressSaveDecision =
    if (isFinished(request = request)) {
        ProgressSaveDecision.Save(progress = request.saved.copy(isRead = true))
    } else {
        ProgressSaveDecision.Skip(reason = ProgressSkipReason.REGRESSED)
    }

private fun unchangedDecision(request: ProgressSaveRequest): ProgressSaveDecision =
    if (isFinished(request = request)) {
        ProgressSaveDecision.Save(progress = request.saved.copy(isRead = true))
    } else {
        ProgressSaveDecision.Skip(reason = ProgressSkipReason.UNCHANGED)
    }
