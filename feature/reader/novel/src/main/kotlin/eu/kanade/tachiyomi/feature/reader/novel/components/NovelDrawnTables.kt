package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.runtime.Immutable

/** The measured table grids of a chapter, by the chapter offset where each table starts. */
@Immutable
internal data class NovelDrawnTables(
    val tables: Map<Int, NovelDrawnTable>,
)
