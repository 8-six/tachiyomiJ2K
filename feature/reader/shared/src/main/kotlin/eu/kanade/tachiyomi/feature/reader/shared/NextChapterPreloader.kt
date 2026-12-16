package eu.kanade.tachiyomi.feature.reader.shared

import android.util.Log
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.session.ChapterLoadState
import eu.kanade.tachiyomi.domain.session.ContentOrigin
import eu.kanade.tachiyomi.domain.session.PreloadDecision
import eu.kanade.tachiyomi.domain.session.PreloadPolicy
import eu.kanade.tachiyomi.domain.session.PreloadRequest
import eu.kanade.tachiyomi.domain.session.PreloadSkipReason
import eu.kanade.tachiyomi.domain.session.ReadingSession
import eu.kanade.tachiyomi.domain.session.decide
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Decides and runs at most one next-chapter preload at a time for one reader session. The policy owns the thresholds
 * and source choice; this class owns the load state, generation checks, and cancellation across chapter changes.
 */
class NextChapterPreloader(
    private val key: WorkKey,
    private val content: ReaderContentLoader,
    private val prefetch: suspend (chapterPath: String, origin: ContentOrigin) -> Boolean,
    private val policy: PreloadPolicy = PreloadPolicy(),
) {
    private var state: ChapterLoadState = ChapterLoadState.NOT_LOADED
    private var target: String? = null
    private var factsTarget: String? = null
    private var isChapterDownloadedCached: Boolean? = null
    private var isNetworkAvailableCached: Boolean? = null
    private var failure: Failure? = null
    private var isPreviousTransitionVisible: Boolean = false
    private var job: Job? = null
    private var requestId: Long = 0L

    fun reset() {
        requestId += 1
        job?.cancel()
        job = null
        target = null
        factsTarget = null
        clearCachedFacts()
        failure = null
        isPreviousTransitionVisible = false
        state = ChapterLoadState.NOT_LOADED
    }

    private fun clearCachedFacts() {
        isChapterDownloadedCached = null
        isNetworkAvailableCached = null
    }

    fun request(
        scope: CoroutineScope,
        session: ReadingSession?,
        position: Long,
        contentLength: Int,
        isTransitionVisible: Boolean,
    ) {
        val current = session ?: return
        val next = current.nextChapter ?: return

        requestChapter(
            scope = scope,
            next = next,
            position = position,
            contentLength = contentLength,
            isTransitionVisible = isTransitionVisible,
        )
    }

    private fun requestChapter(
        scope: CoroutineScope,
        next: Chapter,
        position: Long,
        contentLength: Int?,
        isTransitionVisible: Boolean,
    ) {
        val nextPath = next.path
        val currentTarget = target

        if (currentTarget != null && currentTarget != nextPath) {
            reset()
        }

        if (factsTarget != nextPath) {
            factsTarget = nextPath
            clearCachedFacts()
            failure = null
            isPreviousTransitionVisible = false
        }

        val isTransitionEdge = isTransitionVisible && !isPreviousTransitionVisible

        isPreviousTransitionVisible = isTransitionVisible

        val precheck =
            PreloadRequest(
                nextChapter = next,
                currentPositionIndex = position,
                currentContentLength = contentLength,
                nextChapterState = state,
                // Source availability is optimistic so the cheap check only rejects state or distance.
                isNextChapterDownloaded = true,
                isOnline = true,
                isTransitionVisible = isTransitionVisible,
            )

        if (policy.decide(request = precheck) is PreloadDecision.Skip) return

        val failed = failure

        if (
            state == ChapterLoadState.FAILED &&
            failed != null &&
            !canRetryAfterFailure(
                failure = failed,
                position = position,
                contentLength = contentLength,
                isTransitionEdge = isTransitionEdge,
            )
        ) {
            return
        }

        job?.cancel()

        val currentRequestId = ++requestId

        job =
            scope.launch {
                performRequest(
                    next = next,
                    position = position,
                    contentLength = contentLength,
                    isTransitionVisible = isTransitionVisible,
                    requestId = currentRequestId,
                )
            }
    }

    @Suppress("TooGenericExceptionCaught") // Loader failures are best-effort and must not crash the reader.
    private suspend fun performRequest(
        next: Chapter,
        position: Long,
        contentLength: Int?,
        isTransitionVisible: Boolean,
        requestId: Long,
    ) {
        try {
            val loadedFacts = loadSourceFacts(next)

            if (isCurrentRequest(requestId = requestId)) {
                val request =
                    PreloadRequest(
                        nextChapter = next,
                        currentPositionIndex = position,
                        currentContentLength = contentLength,
                        nextChapterState = state,
                        isNextChapterDownloaded = loadedFacts.isDownloaded,
                        isOnline = loadedFacts.isOnline,
                        isTransitionVisible = isTransitionVisible,
                    )
                val decision = policy.decide(request = request)

                if (decision is PreloadDecision.Skip && decision.reason == PreloadSkipReason.NO_AVAILABLE_SOURCE) {
                    clearCachedFacts()
                }

                applyDecision(
                    decision = decision,
                    requestId = requestId,
                    position = position,
                    contentLength = contentLength,
                )
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            if (isCurrentRequest(requestId = requestId)) {
                Log.w(TAG, "Failed to preload chapter ${next.path}", error)
                state = ChapterLoadState.FAILED
                clearCachedFacts()
                recordFailure(position = position, contentLength = contentLength)
            }
        }
    }

    private suspend fun loadSourceFacts(next: Chapter): SourceFacts {
        val isDownloadedCached = isChapterDownloadedCached
        val isDownloaded =
            if (isDownloadedCached != null) {
                isDownloadedCached
            } else {
                content
                    .isChapterDownloaded(key = key, chapterPath = next.path)
                    .also { isChapterDownloadedCached = it }
            }

        val isOnlineCached = isNetworkAvailableCached
        val isOnline =
            if (isOnlineCached != null) {
                isOnlineCached
            } else {
                content.isNetworkAvailable(key = key).also { isNetworkAvailableCached = it }
            }

        return SourceFacts(isDownloaded = isDownloaded, isOnline = isOnline)
    }

    private suspend fun applyDecision(
        decision: PreloadDecision,
        requestId: Long,
        position: Long,
        contentLength: Int?,
    ) {
        val preload = decision as? PreloadDecision.Preload ?: return

        target = preload.chapterPath
        state = ChapterLoadState.LOADING
        failure = null

        val isReady = prefetch(preload.chapterPath, preload.origin)

        if (isCurrentRequest(requestId = requestId) && target == preload.chapterPath) {
            state = if (isReady) ChapterLoadState.LOADED else ChapterLoadState.FAILED

            if (!isReady) {
                clearCachedFacts()
                recordFailure(position = position, contentLength = contentLength)
            }
        }
    }

    private fun canRetryAfterFailure(
        failure: Failure,
        position: Long,
        contentLength: Int?,
        isTransitionEdge: Boolean,
    ): Boolean {
        val length = contentLength ?: failure.contentLength
        val validLength = if (length != null && length > 0) length else null
        val currentPosition =
            if (validLength != null) {
                position.coerceIn(minimumValue = 0L, maximumValue = validLength.toLong())
            } else {
                failure.position
            }

        val step =
            if (validLength != null) {
                ((validLength.toLong() * RETRY_ADVANCE_PERCENT + PERCENT_MAX - 1) / PERCENT_MAX).coerceAtLeast(1L)
            } else {
                Long.MAX_VALUE
            }

        val hasAdvanced = currentPosition - failure.position >= step

        return isTransitionEdge || hasAdvanced
    }

    private fun recordFailure(
        position: Long,
        contentLength: Int?,
    ) {
        val validLength = if (contentLength != null && contentLength > 0) contentLength else null
        val failedPosition =
            if (validLength != null) {
                position.coerceIn(minimumValue = 0L, maximumValue = validLength.toLong())
            } else {
                position
            }

        failure = Failure(position = failedPosition, contentLength = contentLength)
    }

    private fun isCurrentRequest(requestId: Long): Boolean = requestId == this.requestId

    private data class SourceFacts(
        val isDownloaded: Boolean,
        val isOnline: Boolean,
    )

    private data class Failure(
        val position: Long,
        val contentLength: Int?,
    )

    private companion object {
        const val TAG = "NextChapterPreloader"
        const val RETRY_ADVANCE_PERCENT = 5L
        const val PERCENT_MAX = 100L
    }
}
