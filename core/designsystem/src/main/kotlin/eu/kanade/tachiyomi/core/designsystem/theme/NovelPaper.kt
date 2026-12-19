package eu.kanade.tachiyomi.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** The page and text colors of one novel reading theme. Reading themes ignore the app's color scheme. */
@Immutable
data class NovelPaper(
    val background: Color,
    val text: Color,
)
