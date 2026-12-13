package eu.kanade.tachiyomi.ui.reader.novel

import android.content.Context
import android.content.res.ColorStateList
import android.view.Gravity
import android.view.ViewGroup
import android.widget.GridLayout
import android.widget.LinearLayout
import androidx.annotation.ColorInt
import androidx.annotation.StringRes
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.util.system.getResourceColor
import kotlin.math.roundToInt

// 8SIX -->

/**
 * Picks a color from swatches or as a hex code. With [automatic] set, a neutral button returns 0, meaning "chosen by
 * contrast with the background".
 */
object NovelColorDialog {
    fun show(
        context: Context,
        @StringRes title: Int,
        @ColorInt current: Int,
        swatches: IntArray,
        automatic: Boolean,
        onPick: (Int) -> Unit,
    ) {
        val density = context.resources.displayMetrics.density

        fun dp(value: Int) = (value * density).roundToInt()
        var picked = current
        val content =
            LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(24), dp(16), dp(24), 0)
            }
        val input =
            TextInputEditText(context).apply {
                setText(if (current != 0) NovelReaderTheme.hex(current) else "")
                isSingleLine = true
            }
        val field =
            TextInputLayout(context, null, com.google.android.material.R.attr.textInputOutlinedStyle).apply {
                hint = context.getString(R.string.novel_hex_color)
                addView(input)
            }
        val cards = mutableListOf<Pair<Int, MaterialCardView>>()
        val selectedStroke = context.getResourceColor(R.attr.colorPrimary)
        val outline = context.getResourceColor(R.attr.colorOutlineVariant)

        fun select(color: Int) {
            picked = color
            cards.forEach { (swatch, card) ->
                val selected = swatch == color
                card.strokeWidth = dp(if (selected) 3 else 1)
                card.strokeColor = if (selected) selectedStroke else outline
                card.isChecked = selected
            }
        }
        val grid =
            GridLayout(context).apply {
                columnCount = 5
                useDefaultMargins = false
            }
        swatches.forEach { color ->
            val card =
                MaterialCardView(context).apply {
                    radius = dp(24).toFloat()
                    setCardBackgroundColor(ColorStateList.valueOf(color))
                    cardElevation = 0f
                    isCheckable = true
                    checkedIcon = null
                    contentDescription = NovelReaderTheme.hex(color)
                    setOnClickListener {
                        select(color)
                        input.setText(NovelReaderTheme.hex(color))
                    }
                }
            cards += color to card
            grid.addView(
                card,
                GridLayout.LayoutParams().apply {
                    width = dp(48)
                    height = dp(48)
                    setMargins(dp(4), dp(4), dp(4), dp(4))
                    setGravity(Gravity.CENTER)
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                },
            )
        }
        content.addView(grid, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        content.addView(
            field,
            LinearLayout
                .LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply { topMargin = dp(16) },
        )
        select(current)
        input.doAfterTextChanged { text ->
            val color = NovelReaderTheme.parseHex(text?.toString().orEmpty())
            field.error = if (color == null && !text.isNullOrBlank()) context.getString(R.string.novel_invalid_color) else null
            if (color != null && color != picked) select(color)
        }
        val builder =
            MaterialAlertDialogBuilder(context)
                .setTitle(title)
                .setView(content)
                .setPositiveButton(android.R.string.ok) { _, _ ->
                    NovelReaderTheme.parseHex(input.text?.toString().orEmpty())?.let(onPick) ?: if (picked != 0) onPick(picked) else Unit
                }.setNegativeButton(android.R.string.cancel, null)
        if (automatic) builder.setNeutralButton(R.string.automatic) { _, _ -> onPick(0) }
        builder.show()
    }
}
// 8SIX <--
