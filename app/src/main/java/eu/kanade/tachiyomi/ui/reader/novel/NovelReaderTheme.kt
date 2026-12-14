package eu.kanade.tachiyomi.ui.reader.novel

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import androidx.annotation.ColorInt
import androidx.annotation.StringRes
import androidx.core.content.res.ResourcesCompat
import eu.kanade.tachiyomi.R
import java.io.File

// 8SIX -->

/** Colors of the novel reader's page. [APP] follows the app theme; [CUSTOM] uses the colors the user picked. */
enum class NovelReaderTheme(
    val prefValue: Int,
    @StringRes val stringRes: Int,
    @ColorInt val background: Int,
    @ColorInt val text: Int,
) {
    APP(0, R.string.app_theme, 0, 0),
    LIGHT(1, R.string.novel_theme_light, 0xFFFAFAFA.toInt(), 0xFF1F1F1F.toInt()),
    SEPIA(2, R.string.color_preset_sepia, 0xFFF4ECD8.toInt(), 0xFF5B4636.toInt()),
    DARK(3, R.string.dark, 0xFF1E1E1E.toInt(), 0xFFDDDDDD.toInt()),
    BLACK(4, R.string.black, 0xFF000000.toInt(), 0xFFC4C4C4.toInt()),
    CUSTOM(5, R.string.novel_theme_custom, 0, 0),
    E_INK(6, R.string.e_ink, 0xFFFFFFFF.toInt(), 0xFF000000.toInt()),
    ;

    companion object {
        fun fromPreference(value: Int) = entries.find { it.prefValue == value } ?: APP

        /** Background colors offered for a custom theme. */
        val SWATCHES =
            intArrayOf(
                0xFFFFFFFF.toInt(),
                0xFFF5F5F0.toInt(),
                0xFFFBF0D9.toInt(),
                0xFFEFE3C8.toInt(),
                0xFFE8F0E0.toInt(),
                0xFFE3ECF5.toInt(),
                0xFFF5E6E8.toInt(),
                0xFFD8D8D8.toInt(),
                0xFF3A3A3C.toInt(),
                0xFF2B2A33.toInt(),
                0xFF1B2430.toInt(),
                0xFF1F2A1F.toInt(),
                0xFF332B22.toInt(),
                0xFF121212.toInt(),
                0xFF000000.toInt(),
            )

        /** A readable text color for [background]: near black or near white, by WCAG contrast. */
        @ColorInt
        fun textFor(
            @ColorInt background: Int,
        ): Int {
            val dark = 0xFF1F1F1F.toInt()
            val light = 0xFFE6E6E6.toInt()
            return if (contrast(dark, background) >= contrast(light, background)) dark else light
        }

        /** WCAG relative luminance of an opaque color. */
        fun luminance(
            @ColorInt color: Int,
        ): Double {
            fun channel(shift: Int): Double {
                val value = (color shr shift and 0xFF) / 255.0
                return if (value <= 0.03928) value / 12.92 else Math.pow((value + 0.055) / 1.055, 2.4)
            }
            return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
        }

        fun contrast(
            @ColorInt a: Int,
            @ColorInt b: Int,
        ): Double {
            val la = luminance(a)
            val lb = luminance(b)
            return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
        }

        fun isLight(
            @ColorInt color: Int,
        ) = luminance(color) > 0.5

        fun hex(
            @ColorInt color: Int,
        ) = String.format("#%06X", color and 0xFFFFFF)

        /** An opaque color from "#RRGGBB" or "RRGGBB", or null. */
        @ColorInt
        fun parseHex(text: String): Int? {
            val value = text.trim().removePrefix("#")
            if (value.length != 6) return null
            return value.toIntOrNull(16)?.let { it or 0xFF000000.toInt() }
        }
    }
}

/**
 * Fonts of the novel reader: the built-in families, and fonts the user imported, copied to `files/fonts`. A choice is
 * stored as [DEFAULT], [SERIF], [MONOSPACE] or [FILE_PREFIX] followed by the file name.
 */
object NovelFonts {
    const val DEFAULT = "default"
    const val SERIF = "serif"
    const val MONOSPACE = "monospace"
    const val NUNITO = "nunito"
    const val FILE_PREFIX = "file:"
    private val EXTENSIONS = setOf("ttf", "otf")

    fun directory(context: Context) = File(context.filesDir, "fonts").apply { mkdirs() }

    /** Imported font files, by name. */
    fun imported(context: Context): List<File> =
        directory(context)
            .listFiles()
            ?.filter { it.extension.lowercase() in EXTENSIONS }
            ?.sortedBy { it.name.lowercase() }
            .orEmpty()

    fun typeface(
        context: Context,
        choice: String,
    ): Typeface =
        when {
            choice == SERIF -> Typeface.SERIF
            choice == MONOSPACE -> Typeface.MONOSPACE
            choice == NUNITO -> ResourcesCompat.getFont(context, R.font.nunito_variable) ?: Typeface.DEFAULT
            choice.startsWith(FILE_PREFIX) -> {
                val file = File(directory(context), choice.removePrefix(FILE_PREFIX))
                if (file.exists()) runCatching { Typeface.createFromFile(file) }.getOrNull() ?: Typeface.DEFAULT else Typeface.DEFAULT
            }
            else -> Typeface.DEFAULT
        }

    /** A font's name for lists: the file name without its extension. */
    fun displayName(file: File) = file.nameWithoutExtension.replace('_', ' ')

    /**
     * Copies a TTF or OTF file into the fonts folder and returns its choice value. Fails when the file is not a font
     * Android can load (WOFF is not).
     */
    fun import(
        context: Context,
        uri: Uri,
        name: String,
    ): String {
        val extension = name.substringAfterLast('.', "").lowercase()
        require(extension in EXTENSIONS) { "not a TTF or OTF file" }
        val safeName = name.replace(Regex("""[^\w.\- ]"""), "_")
        val target = File(directory(context), safeName)
        val temp = File(directory(context), "$safeName.tmp")
        try {
            context.contentResolver.openInputStream(uri)?.use { input -> temp.outputStream().use { input.copyTo(it) } }
                ?: error("could not open the file")
            // Android returns the default font instead of failing on some bad files; a font file has a table header
            val header = temp.inputStream().use { stream -> ByteArray(4).also { stream.read(it) } }
            val tag = String(header, Charsets.ISO_8859_1)
            require(tag == "OTTO" || tag == "true" || header.contentEquals(byteArrayOf(0, 1, 0, 0))) { "not a TTF or OTF file" }
            Typeface.createFromFile(temp)
            temp.renameTo(target) || error("could not save the font")
        } finally {
            temp.delete()
        }
        return FILE_PREFIX + target.name
    }

    fun delete(
        context: Context,
        choice: String,
    ) {
        if (choice.startsWith(FILE_PREFIX)) File(directory(context), choice.removePrefix(FILE_PREFIX)).delete()
    }
}
// 8SIX <--
