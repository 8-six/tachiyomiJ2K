package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import eu.kanade.tachiyomi.feature.reader.novel.state.isLoadableFont
import java.io.File

/** The family of an imported font file, or null when the file is gone or broken, so text falls back as in J2K. */
internal fun importedFontFamily(path: String): FontFamily? {
    val file = File(path)

    return if (file.isLoadableFont()) FontFamily(Font(file)) else null
}
