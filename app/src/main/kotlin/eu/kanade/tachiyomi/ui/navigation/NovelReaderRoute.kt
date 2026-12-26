package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data class NovelReaderRoute(
    val sourceId: Long,
    val path: String,
    val chapterPath: String,
    val transition: ReaderTransition? = null,
) : NavKey
