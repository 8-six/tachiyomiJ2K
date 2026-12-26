package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import eu.kanade.tachiyomi.core.ui.transition.TachiSharedTransitionDirection
import eu.kanade.tachiyomi.core.ui.transition.tachiSharedBounds
import kotlinx.serialization.Serializable

/**
 * What a reader should smoothly return to, as J2K's activity transition name. Details chapters map back to the row of
 * the chapter being read, when it was in the list's visible range; the library play button has one name per work.
 */
@Serializable
data class ReaderTransition(
    val isFromLibrary: Boolean = false,
    /** The chapters visible in the details list when the reader opened. */
    val visibleChapterPaths: List<String> = emptyList(),
)

internal fun detailsChapterTransitionKey(
    sourceId: Long,
    path: String,
    chapterPath: String,
): String = "details chapter $sourceId:$path:$chapterPath transition"

internal fun libraryChapterTransitionKey(
    sourceId: Long,
    path: String,
): String = "library chapter $sourceId:$path transition"

internal fun MangaReaderRoute.transitionKey(currentChapterPath: String): String? =
    readerTransitionKey(
        transition = transition,
        sourceId = sourceId,
        path = path,
        startChapterPath = chapterPath,
        currentChapterPath = currentChapterPath,
    )

internal fun NovelReaderRoute.transitionKey(currentChapterPath: String): String? =
    readerTransitionKey(
        transition = transition,
        sourceId = sourceId,
        path = path,
        startChapterPath = chapterPath,
        currentChapterPath = currentChapterPath,
    )

private fun readerTransitionKey(
    transition: ReaderTransition?,
    sourceId: Long,
    path: String,
    startChapterPath: String,
    currentChapterPath: String,
): String? {
    val chapterPath = currentChapterPath.ifBlank { startChapterPath }

    // J2K closes without a transition when reading moved to a chapter outside the visible range it opened with.
    return when {
        transition == null -> null
        transition.isFromLibrary -> libraryChapterTransitionKey(sourceId = sourceId, path = path)
        transition.visibleChapterPaths.isNotEmpty() && chapterPath !in transition.visibleChapterPaths -> null
        else -> detailsChapterTransitionKey(sourceId = sourceId, path = path, chapterPath = chapterPath)
    }
}

internal fun PageMotionState.sharedTransitionDirection(): TachiSharedTransitionDirection =
    if (kind == PageMotionKind.PUSH || kind == PageMotionKind.TAB) {
        TachiSharedTransitionDirection.FORWARD
    } else {
        TachiSharedTransitionDirection.RETURNING
    }

/** The whole reader surface is J2K's `android.R.id.content` target of the container transform. */
@Composable
internal fun ReaderTransitionHost(
    transitionKey: String?,
    content: @Composable () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize().tachiSharedBounds(transitionKey)) { content() }
}
