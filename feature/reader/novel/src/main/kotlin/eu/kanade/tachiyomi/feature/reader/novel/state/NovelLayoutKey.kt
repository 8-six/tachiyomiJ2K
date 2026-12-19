package eu.kanade.tachiyomi.feature.reader.novel.state

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle

/**
 * What a chapter's paged layout depends on. The text counts by length and hash, so a reloaded chapter with other text
 * measures again; [style] leaves out the color, which is applied when drawing, so a theme change reuses the layout.
 */
@Immutable
data class NovelLayoutKey(
    val chapterPath: String,
    val textLength: Int,
    val textHash: Int,
    val width: Int,
    val style: TextStyle,
    val density: Float,
    val fontScale: Float,
    val isBionic: Boolean,
    val paragraphSpacingTenths: Int,
    /** A chapter's paged layout depends on its height too when an image is sized to fit a page. */
    val pageHeight: Int = 0,
    /** Document styles, tables and image sizes that change the measured text, compressed into one key field. */
    val contentHash: Int = 0,
) {
    companion object {
        /** About three long chapters of laid-out text, or a dozen short ones. */
        const val MAX_CHARACTERS = 1_500_000L
        const val MAX_ENTRIES = 12
    }
}
