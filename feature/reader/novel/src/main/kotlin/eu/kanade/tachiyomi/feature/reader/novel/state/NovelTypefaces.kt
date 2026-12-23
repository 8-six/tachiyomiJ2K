package eu.kanade.tachiyomi.feature.reader.novel.state

import android.graphics.Typeface
import android.util.Log
import java.io.File

/**
 * Whether the system can draw with this font file. An imported file can break after the import, by a cut copy or a
 * backup tool, and Compose throws while it draws text with a font that does not load.
 */
@Suppress("TooGenericExceptionCaught") // A cut file throws IndexOutOfBoundsException or others, by Android version.
internal fun File.isLoadableFont(): Boolean =
    try {
        isFile && Typeface.Builder(this).build() != null
    } catch (error: RuntimeException) {
        Log.w("NovelTypefaces", "The font could not be loaded", error)
        false
    }
