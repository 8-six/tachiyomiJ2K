package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.runtime.Immutable

/** A chapter row the details list should bring into view once the reader has been confirmed closed. */
@Immutable
internal data class ReaderReturnTarget(
    val sourceId: Long,
    val path: String,
    val chapterPath: String,
)
