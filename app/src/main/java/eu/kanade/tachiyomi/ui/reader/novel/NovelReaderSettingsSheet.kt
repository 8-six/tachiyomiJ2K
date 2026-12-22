package eu.kanade.tachiyomi.ui.reader.novel

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.shape.ShapeAppearanceModel
import com.google.android.material.slider.Slider
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import eu.kanade.tachiyomi.databinding.NovelReaderGeneralSheetBinding
import eu.kanade.tachiyomi.databinding.NovelReaderSettingsSheetBinding
import eu.kanade.tachiyomi.ui.main.SearchActivity
import eu.kanade.tachiyomi.util.system.getResourceColor
import eu.kanade.tachiyomi.widget.TabbedBottomSheetDialog
import uy.kohesive.injekt.injectLazy
import java.util.Locale
import kotlin.math.roundToInt

// 8SIX -->

/** Display options for the novel reader. Changes apply to the current chapter immediately. */
class NovelReaderSettingsSheet(
    private val activity: Activity,
    private val readingMode: Int,
    private val onReadingMode: (Int) -> Unit,
    private val onImportFont: () -> Unit,
) : TabbedBottomSheetDialog(activity) {
    private val preferences: PreferencesHelper by injectLazy()
    private val general = NovelReaderGeneralSheetBinding.inflate(activity.layoutInflater)
    private val appearance = NovelReaderSettingsSheetBinding.inflate(activity.layoutInflater)

    // The pager queries its adapter during the superclass constructor, before the tab views exist.
    private var pages: List<View>? = null

    override fun getTabViews() = pages.orEmpty()

    override fun getTabTitles() = listOf(R.string.general, R.string.appearance)

    init {
        pages = listOf(general.root, appearance.root)
        binding.pager.adapter?.notifyDataSetChanged()
        // The same shortcut to the full reader settings as the manga reader's sheet
        binding.menu.isVisible = true
        binding.menu.contentDescription = context.getString(R.string.reader_settings)
        binding.menu.tooltipText = context.getString(R.string.reader_settings)
        binding.menu.setImageDrawable(ContextCompat.getDrawable(context, R.drawable.ic_outline_settings_24dp))
        binding.menu.setOnClickListener {
            activity.startActivity(SearchActivity.openReaderSettings(activity))
            dismiss()
        }
        // Room for the navigation bar under the last row
        val navigationBar =
            ViewCompat
                .getRootWindowInsets(activity.window.decorView)
                ?.getInsetsIgnoringVisibility(WindowInsetsCompat.Type.navigationBars())
                ?.bottom ?: 0
        listOf(general.content, appearance.content).forEach {
            it.updatePadding(bottom = it.paddingBottom + navigationBar)
        }
        setupMode()
        setupThemes()
        appearance.savedThemes.setOnClickListener { openSavedThemes() }
        setupFonts()
        slider(appearance.textSize, appearance.textSizeValue, 12..36, 1, preferences.novelTextSize()) { "$it" }
        slider(appearance.lineHeight, appearance.lineHeightValue, 10..25, 1, preferences.novelLineHeight()) { tenths(it) }
        slider(appearance.paragraphSpacing, appearance.paragraphSpacingValue, 0..20, 1, preferences.novelParagraphSpacing()) { tenths(it) }
        slider(appearance.sideMargins, appearance.sideMarginsValue, 0..64, 4, preferences.novelHorizontalMargin()) { "$it dp" }
        val alignments = listOf(R.string.novel_align_start, R.string.novel_align_center, R.string.novel_align_end, R.string.novel_justify)
        appearance.alignment.apply {
            setEntries(alignments.map(context::getString))
            setSelection(
                preferences.novelAlignment().get().takeIf { it in alignments.indices } ?: if (preferences.novelJustify().get()) 3 else 0,
            )
            onItemSelectedListener = { preferences.novelAlignment().set(it) }
        }
        appearance.hyphenation.isChecked = preferences.novelHyphenation().get()
        appearance.hyphenation.setOnCheckedChangeListener { _, checked -> preferences.novelHyphenation().set(checked) }
        appearance.bionic.isChecked = preferences.novelBionicReading().get()
        appearance.bionic.setOnCheckedChangeListener { _, checked -> preferences.novelBionicReading().set(checked) }
        slider(
            general.autoScrollSpeed,
            general.autoScrollSpeedValue,
            NovelAutoScroll.MIN_SPEED..NovelAutoScroll.MAX_SPEED,
            1,
            preferences.novelAutoScrollSpeed(),
        ) { "$it" }
    }

    private fun openSavedThemes() {
        val preference = preferences.novelSavedThemes()
        val saved = preference.get()
        val palettes =
            saved.sorted().mapNotNull { entry ->
                val colors = entry.split(':', limit = 2)
                val background = colors.firstOrNull()?.let(NovelReaderTheme::parseHex) ?: return@mapNotNull null
                val text = colors.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
                Triple(entry, background, text)
            }
        val dialog =
            MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.novel_saved_themes)
                .setNegativeButton(R.string.close, null)
        if (palettes.isEmpty()) {
            dialog.setMessage(R.string.novel_no_saved_themes)
        } else {
            dialog.setItems(palettes.map { (_, background, _) -> NovelReaderTheme.hex(background) }.toTypedArray()) { _, index ->
                val (entry, background, text) = palettes[index]
                MaterialAlertDialogBuilder(activity)
                    .setTitle(NovelReaderTheme.hex(background))
                    .setPositiveButton(R.string.apply) { _, _ ->
                        preferences.novelCustomBackground().set(background)
                        preferences.novelCustomText().set(text)
                        preferences.novelTheme().set(NovelReaderTheme.CUSTOM.prefValue)
                        setupThemes()
                    }.setNeutralButton(R.string.delete) { _, _ -> preference.set(preference.get() - entry) }
                    .setNegativeButton(R.string.cancel, null)
                    .show()
            }
        }
        if (preferences.novelTheme().get() == NovelReaderTheme.CUSTOM.prefValue && saved.size < 24) {
            dialog.setPositiveButton(R.string.novel_save_theme) { _, _ ->
                val background = NovelReaderTheme.hex(preferences.novelCustomBackground().get())
                preference.set(preference.get() + "$background:${preferences.novelCustomText().get()}")
            }
        }
        dialog.show()
    }

    private fun tenths(value: Int) = String.format(Locale.getDefault(), "%.1f", value / 10f)

    private fun setupMode() {
        val modes =
            listOf(
                NovelReaderViewModel.MODE_DEFAULT to R.string.use_default,
                NovelReaderViewModel.MODE_CONTINUOUS to R.string.novel_mode_continuous_short,
                NovelReaderViewModel.MODE_CHAPTER to R.string.novel_mode_chapter_short,
                NovelReaderViewModel.MODE_PAGED to R.string.paged,
            )
        general.readingMode.apply {
            setEntries(modes.map { activity.getString(it.second) })
            setSelection(modes.indexOfFirst { it.first == readingMode }.coerceAtLeast(0))
            onItemSelectedListener = { position -> onReadingMode(modes[position].first) }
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
        val row = appearance.themeRow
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
                    shapeAppearanceModel =
                        ShapeAppearanceModel
                            .builder(
                                context,
                                com.google.android.material.R.style.ShapeAppearance_Material3_Corner_Full,
                                0,
                            ).build()
                    cardElevation = 0f
                    setCardBackgroundColor(ColorStateList.valueOf(background))
                    strokeWidth = dp(if (theme == selected) 3 else 1)
                    strokeColor = if (theme == selected) primary else outline
                    contentDescription = context.getString(theme.stringRes)
                    isCheckable = true
                    isChecked = theme == selected
                    // The primary ring marks the choice; a check mark would cover the sample text.
                    // Not null: the card animates the icon's alpha
                    checkedIcon = ColorDrawable(Color.TRANSPARENT)
                    addView(
                        TextView(context).apply {
                            this.text = context.getString(R.string.novel_theme_sample)
                            setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_TitleMedium)
                            setTextColor(text)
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
                },
                LinearLayout.LayoutParams(dp(72), ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(4) },
            )
            row.addView(item)
        }
    }

    fun setupFonts() {
        val group = appearance.fontGroup
        group.removeAllViews()
        val current = preferences.novelFont().get()
        val choices =
            listOf(
                NovelFonts.DEFAULT to context.getString(R.string.font_system),
                NovelFonts.SERIF to context.getString(R.string.font_serif),
                NovelFonts.MONOSPACE to context.getString(R.string.font_monospace),
                NovelFonts.NUNITO to context.getString(R.string.novel_font_nunito),
            ) + NovelFonts.imported(context).map { NovelFonts.FILE_PREFIX + it.name to NovelFonts.displayName(it) }
        choices.forEach { (value, name) ->
            val chip =
                Chip(context, null, com.google.android.material.R.attr.chipStyle).apply {
                    text = name
                    setEnsureMinTouchTargetSize(true)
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
                setEnsureMinTouchTargetSize(true)
                setChipIconResource(R.drawable.ic_add_24dp)
                isChipIconVisible = true
                isCheckable = false
                setOnClickListener { onImportFont() }
            },
        )
    }
}
// 8SIX <--
