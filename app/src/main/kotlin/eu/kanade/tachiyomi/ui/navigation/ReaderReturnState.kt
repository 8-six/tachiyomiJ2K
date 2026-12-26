package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.core.domain.WorkKey

/**
 * Remembers where the reader stopped. While a predictive back gesture only previews the details, the back stack does
 * not change and nothing is requested; a confirmed pop outside the visible range asks the details to show that row.
 */
@Stable
internal class ReaderReturnState {
    private data class OpenReader(
        val key: WorkKey,
        val transition: ReaderTransition?,
        val startChapterPath: String,
        val currentChapterPath: String,
    )

    private var reader: OpenReader? = null
    private var lastTop: NavKey? = null

    var pendingTarget by mutableStateOf<ReaderReturnTarget?>(null)
        private set

    fun readerShown(
        key: WorkKey,
        transition: ReaderTransition?,
        startChapterPath: String,
        currentChapterPath: String,
    ) {
        reader =
            OpenReader(
                key = key,
                transition = transition,
                startChapterPath = startChapterPath,
                currentChapterPath = currentChapterPath,
            )
    }

    fun onBackStackChanged(stack: List<NavKey>) {
        val current = stack.lastOrNull()
        val previous = lastTop

        if (current == previous) return

        lastTop = current
        pendingTarget = returnTarget(previous = previous, current = current)
    }

    fun targetShown(target: ReaderReturnTarget) {
        if (pendingTarget == target) pendingTarget = null
    }

    private fun returnTarget(
        previous: NavKey?,
        current: NavKey?,
    ): ReaderReturnTarget? {
        val open = reader ?: return null
        val transition = open.transition?.takeUnless { it.isFromLibrary }
        val chapterPath = open.currentChapterPath.ifBlank { open.startChapterPath }
        val isReturning = previous?.readerWork() == open.key && current?.isEntryFor(open.key) == true
        val isOutsideVisible = transition != null && chapterPath !in transition.visibleChapterPaths

        return if (isReturning && isOutsideVisible) {
            ReaderReturnTarget(
                sourceId = open.key.sourceId,
                path = open.key.path,
                chapterPath = chapterPath,
            )
        } else {
            null
        }
    }
}

private fun NavKey.readerWork(): WorkKey? =
    when (this) {
        is MangaReaderRoute -> WorkKey(sourceId = sourceId, path = path)
        is NovelReaderRoute -> WorkKey(sourceId = sourceId, path = path)
        else -> null
    }

private fun NavKey.isEntryFor(work: WorkKey): Boolean = this is EntryRoute && key() == work
