package eu.kanade.tachiyomi.ui.reader.novel

import android.app.Activity
import android.content.res.ColorStateList
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.slider.Slider
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import eu.kanade.tachiyomi.databinding.NovelReaderSettingsSheetBinding
import eu.kanade.tachiyomi.util.system.getResourceColor
import eu.kanade.tachiyomi.widget.E2EBottomSheetDialog
import uy.kohesive.injekt.injectLazy
import java.util.Locale
import kotlin.math.roundToInt

// 8SIX -->

/**
 * The novel reader's settings panel: only what changes how text reads (mode, theme, font, size, spacing, margins,
 * justification, hyphenation). Every change is saved at once and the reader lays the text out again in place. The
 * rest is in Settings → Reader → Novel.
 */
class NovelReaderSettingsSheet(
    private val activity: Activity,
    private val onImportFont: () -> Unit,
) : E2EBottomSheetDialog<NovelReaderSettingsSheetBinding>(activity) {
    private val preferences: PreferencesHelper by injectLazy()

    override fun createBinding(inflater: LayoutInflater) = NovelReaderSettingsSheetBinding.inflate(inflater)

    init {
        // Room for the navigation bar under the last row
        val navigationBar =
            ViewCompat
                .getRootWindowInsets(activity.window.decorView)
                ?.getInsetsIgnoringVisibility(WindowInsetsCompat.Type.navigationBars())
                ?.bottom ?: 0
        binding.content.updatePadding(bottom = binding.content.paddingBottom + navigationBar)
        setupMode()
        setupThemes()
        setupFonts()
        slider(binding.textSize, binding.textSizeValue, 12..36, 1, preferences.novelTextSize()) { "$it" }
        slider(binding.lineHeight, binding.lineHeightValue, 10..25, 1, preferences.novelLineHeight()) { tenths(it) }
        slider(binding.paragraphSpacing, binding.paragraphSpacingValue, 0..20, 1, preferences.novelParagraphSpacing()) { tenths(it) }
        slider(binding.sideMargins, binding.sideMarginsValue, 0..64, 4, preferences.novelHorizontalMargin()) { "$it dp" }
        binding.justify.isChecked = preferences.novelJustify().get()
        binding.justify.setOnCheckedChangeListener { _, checked -> preferences.novelJustify().set(checked) }
        binding.hyphenation.isChecked = preferences.novelHyphenation().get()
        binding.hyphenation.setOnCheckedChangeListener { _, checked -> preferences.novelHyphenation().set(checked) }
        binding.bionic.isChecked = preferences.novelBionicReading().get()
        binding.bionic.setOnCheckedChangeListener { _, checked -> preferences.novelBionicReading().set(checked) }
        slider(
            binding.autoScrollSpeed,
            binding.autoScrollSpeedValue,
            NovelAutoScroll.MIN_SPEED..NovelAutoScroll.MAX_SPEED,
            1,
            preferences.novelAutoScrollSpeed(),
        ) { "$it" }
    }

    private fun tenths(value: Int) = String.format(Locale.getDefault(), "%.1f", value / 10f)

    private fun setupMode() {
        val buttons =
            mapOf(
                NovelReaderViewModel.MODE_CONTINUOUS to binding.modeContinuous.id,
                NovelReaderViewModel.MODE_CHAPTER to binding.modeChapter.id,
                NovelReaderViewModel.MODE_PAGED to binding.modePaged.id,
            )
        binding.modeGroup.check(buttons[preferences.novelReadingMode().get()] ?: binding.modeContinuous.id)
        binding.modeGroup.addOnButtonCheckedListener { _, id, checked ->
            if (!checked) return@addOnButtonCheckedListener
            val mode = buttons.entries.find { it.value == id }?.key ?: return@addOnButtonCheckedListener
            if (mode != preferences.novelReadingMode().get()) preferences.novelReadingMode().set(mode)
        }
    }

    private fun slider(
        slider: Slider,
        valueView: TextView,
        range: IntRange,
        step: Int,
        preference: com.fredporciuncula.flow.preferences.Preference<Int>,
        format: (Int) -> String,
    ) {
        slider.valueFrom = range.first.toFloat()
        slider.valueTo = range.last.toFloat()
        slider.stepSize = step.toFloat()
        val current = preference.get().coerceIn(range)
        slider.value = (current - (current - range.first) % step).toFloat()
        valueView.text = format(current)
        slider.addOnChangeListener { _, value, fromUser ->
            valueView.text = format(value.roundToInt())
            if (fromUser) preference.set(value.roundToInt())
        }
    }

    private fun setupThemes() {
        val row = binding.themeRow
        row.removeAllViews()
        val density = context.resources.displayMetrics.density

        fun dp(value: Int) = (value * density).roundToInt()
        val selected = NovelReaderTheme.fromPreference(preferences.novelTheme().get())
        val primary = context.getResourceColor(R.attr.colorPrimary)
        val outline = context.getResourceColor(R.attr.colorOutlineVariant)
        NovelReaderTheme.entries.forEach { theme ->
            val (background, text) =
                when (theme) {
                    NovelReaderTheme.APP ->
                        activity.getResourceColor(android.R.attr.colorBackground) to activity.getResourceColor(R.attr.colorOnBackground)
                    NovelReaderTheme.CUSTOM -> {
                        val background = preferences.novelCustomBackground().get()
                        background to (preferences.novelCustomText().get().takeIf { it != 0 } ?: NovelReaderTheme.textFor(background))
                    }
                    else -> theme.background to theme.text
                }
            val item =
                LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    setPadding(dp(4), 0, dp(4), 0)
                }
            val card =
                MaterialCardView(context).apply {
                    radius = dp(28).toFloat()
                    cardElevation = 0f
                    setCardBackgroundColor(ColorStateList.valueOf(background))
                    strokeWidth = dp(if (theme == selected) 3 else 1)
                    strokeColor = if (theme == selected) primary else outline
                    contentDescription = context.getString(theme.stringRes)
                    isChecked = theme == selected
                    addView(
                        TextView(context).apply {
                            this.text = context.getString(R.string.novel_theme_sample)
                            setTextColor(text)
                            textSize = 18f
                            gravity = Gravity.CENTER
                            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                        },
                        ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
                    )
                    setOnClickListener {
                        if (theme == NovelReaderTheme.CUSTOM && selected == NovelReaderTheme.CUSTOM) {
                            NovelColorDialog.show(
                                activity,
                                R.string.background_color,
                                preferences.novelCustomBackground().get(),
                                NovelReaderTheme.SWATCHES,
                                automatic = false,
                            ) { color ->
                                preferences.novelCustomBackground().set(color)
                                setupThemes()
                            }
                            return@setOnClickListener
                        }
                        preferences.novelTheme().set(theme.prefValue)
                        setupThemes()
                    }
                }
            item.addView(card, LinearLayout.LayoutParams(dp(56), dp(56)))
            item.addView(
                TextView(context).apply {
                    setText(theme.stringRes)
                    setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_LabelMedium)
                    setTextColor(context.getResourceColor(if (theme == selected) R.attr.colorPrimary else R.attr.colorOnSurfaceVariant))
                    gravity = Gravity.CENTER
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                    maxLines = 1
                },
                LinearLayout.LayoutParams(dp(72), ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(4) },
            )
            row.addView(item)
        }
    }

    fun setupFonts() {
        val group = binding.fontGroup
        group.removeAllViews()
        val current = preferences.novelFont().get()
        val choices =
            listOf(
                NovelFonts.DEFAULT to context.getString(R.string.font_system),
                NovelFonts.SERIF to context.getString(R.string.font_serif),
                NovelFonts.MONOSPACE to context.getString(R.string.font_monospace),
            ) + NovelFonts.imported(context).map { NovelFonts.FILE_PREFIX + it.name to NovelFonts.displayName(it) }
        choices.forEach { (value, name) ->
            val chip =
                Chip(context, null, com.google.android.material.R.attr.chipStyle).apply {
                    text = name
                    isCheckable = true
                    isChecked = value == current
                    typeface = NovelFonts.typeface(context, value)
                    setOnClickListener {
                        preferences.novelFont().set(value)
                        setupFonts()
                    }
                    if (value.startsWith(NovelFonts.FILE_PREFIX)) {
                        setOnLongClickListener {
                            MaterialAlertDialogBuilder(activity)
                                .setTitle(R.string.novel_delete_font)
                                .setMessage(context.getString(R.string.novel_delete_font_message, name))
                                .setPositiveButton(R.string.delete) { _, _ ->
                                    if (preferences.novelFont().get() == value) preferences.novelFont().set(NovelFonts.DEFAULT)
                                    NovelFonts.delete(context, value)
                                    setupFonts()
                                }.setNegativeButton(android.R.string.cancel, null)
                                .show()
                            true
                        }
                    }
                }
            group.addView(chip)
        }
        group.addView(
            Chip(context, null, com.google.android.material.R.attr.chipStyle).apply {
                text = context.getString(R.string.novel_import_font)
                setChipIconResource(R.drawable.ic_add_24dp)
                isChipIconVisible = true
                isCheckable = false
                setOnClickListener { onImportFont() }
            },
        )
    }
}
// 8SIX <--
