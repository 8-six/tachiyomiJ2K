package eu.kanade.tachiyomi.feature.reader.novel.state

import androidx.compose.runtime.Immutable

/** A request to move one screen forward or back, as a volume key asks; [id] tells two equal requests apart. */
@Immutable
data class NovelPageTurn(
    val isForward: Boolean,
    val id: Long,
)
