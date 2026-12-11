package eu.kanade.tachiyomi.ui.manga.chapter

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.os.Build
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ImageSpan
import androidx.core.content.ContextCompat
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.util.system.dpToPx
import eu.kanade.tachiyomi.util.system.getResourceColor

// KMK -->

/** Picks the color of a chapter bookmark from a fixed palette; 0 is the theme default. */
object BookmarkColorDialog {
    // 8SIX -->

    /**
     * The stored value (also in backups) stays the fixed ARGB of each entry; what is drawn comes from
     * the `bookmark_*` color resources, which have lighter variants in dark mode.
     */
    private class Entry(
        val nameRes: Int,
        val stored: Int,
        val colorRes: Int?,
    )

    private val palette =
        listOf(
            Entry(R.string.bookmark_color_default, 0, null),
            Entry(R.string.bookmark_color_red, Color.rgb(0xE5, 0x39, 0x35), R.color.bookmark_red),
            Entry(R.string.bookmark_color_orange, Color.rgb(0xFB, 0x8C, 0x00), R.color.bookmark_orange),
            Entry(R.string.bookmark_color_yellow, Color.rgb(0xFD, 0xD8, 0x35), R.color.bookmark_yellow),
            Entry(R.string.bookmark_color_green, Color.rgb(0x43, 0xA0, 0x47), R.color.bookmark_green),
            Entry(R.string.bookmark_color_blue, Color.rgb(0x1E, 0x88, 0xE5), R.color.bookmark_blue),
            Entry(R.string.bookmark_color_purple, Color.rgb(0x8E, 0x24, 0xAA), R.color.bookmark_purple),
            Entry(R.string.bookmark_color_pink, Color.rgb(0xEC, 0x40, 0x7A), R.color.bookmark_pink),
        )

    /** The color to draw for a stored bookmark color, following the current theme. */
    fun displayColor(
        context: Context,
        stored: Int,
    ): Int {
        val res = palette.firstOrNull { it.stored == stored && stored != 0 }?.colorRes
        return when {
            res != null -> ContextCompat.getColor(context, res)
            stored != 0 -> stored // a color from another app's backup
            else -> context.getResourceColor(R.attr.colorPrimary)
        }
    }
    // 8SIX <--

    private val searchNames = listOf("default", "red", "orange", "yellow", "green", "blue", "purple", "pink")

    /** Color for an English name used in library search (`bookmark_color:red`), or null if unknown. */
    fun colorForName(name: String): Int? = searchNames.indexOf(name.lowercase()).takeIf { it >= 0 }?.let { palette[it].stored }

    fun show(
        activity: Activity,
        current: Int,
        onPick: (Int) -> Unit,
    ) {
        // 8SIX -->
        val size = 18.dpToPx
        // ALIGN_CENTER only exists from API 29; older versions would draw the swatch at the bottom
        val alignment =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ImageSpan.ALIGN_CENTER else ImageSpan.ALIGN_BASELINE
        val labels =
            palette
                .map { entry ->
                    val swatch =
                        ContextCompat.getDrawable(activity, R.drawable.filled_circle)!!.mutate().apply {
                            setTint(displayColor(activity, entry.stored))
                            setBounds(0, 0, size, size)
                        }
                    SpannableString("  " + activity.getString(entry.nameRes)).apply {
                        setSpan(ImageSpan(swatch, alignment), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    }
                }.toTypedArray()
        // 8SIX <--
        MaterialAlertDialogBuilder(activity)
            .setTitle(R.string.bookmark_color)
            .setSingleChoiceItems(labels, palette.indexOfFirst { it.stored == current }.coerceAtLeast(0)) { dialog, which ->
                onPick(palette[which].stored)
                dialog.dismiss()
            }.setNegativeButton(android.R.string.cancel, null)
            .show()
    }
}
// KMK <--
