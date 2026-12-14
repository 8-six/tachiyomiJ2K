package eu.kanade.tachiyomi.ui.reader.novel

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.card.MaterialCardView
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.databinding.NovelHighlightSheetBinding
import eu.kanade.tachiyomi.novel.highlight.NovelHighlight
import eu.kanade.tachiyomi.novel.highlight.NovelHighlightColors
import eu.kanade.tachiyomi.util.system.dpToPx
import eu.kanade.tachiyomi.util.system.getResourceColor
import eu.kanade.tachiyomi.widget.E2EBottomSheetDialog

// 8SIX -->

/**
 * Creates or edits one highlight: pick a color, add an optional note, then save, delete or copy the passage.
 * A highlight with a null id has not been saved yet, so there is nothing to delete.
 */
class NovelHighlightSheet(
    activity: Activity,
    private val highlight: NovelHighlight,
    private val onSave: (NovelHighlight) -> Unit,
    private val onDelete: ((NovelHighlight) -> Unit)?,
    private val onCopy: (String) -> Unit,
    private val onDismissed: () -> Unit,
) : E2EBottomSheetDialog<NovelHighlightSheetBinding>(activity) {
    private var selectedColor: NovelHighlightColors = NovelHighlightColors.of(highlight.color)

    override fun createBinding(inflater: LayoutInflater) = NovelHighlightSheetBinding.inflate(inflater)

    init {
        ViewCompat.setAccessibilityPaneTitle(binding.root, context.getString(R.string.novel_highlight))
        // Room for the navigation bar under the button row
        val navigationBar =
            ViewCompat
                .getRootWindowInsets(activity.window.decorView)
                ?.getInsetsIgnoringVisibility(WindowInsetsCompat.Type.navigationBars())
                ?.bottom ?: 0
        binding.content.updatePadding(bottom = binding.content.paddingBottom + navigationBar)
        binding.passage.text = highlight.text
        binding.note.setText(highlight.note.orEmpty())
        binding.deleteButton.visibility = if (onDelete != null) View.VISIBLE else View.GONE
        setOnDismissListener { onDismissed() }
        setupColors()
        updatePassageBar()
        binding.copyButton.setOnClickListener { onCopy(highlight.text) }
        binding.saveButton.setOnClickListener {
            val note =
                binding.note.text
                    ?.toString()
                    .orEmpty()
                    .trim()
                    .ifEmpty { null }
            onSave(highlight.copy(color = selectedColor.ordinal, note = note))
            dismiss()
        }
        binding.deleteButton.setOnClickListener {
            onDelete?.invoke(highlight)
            dismiss()
        }
        // Expanded, with the note field kept above the keyboard; the keyboard is not shown on its own
        sheetBehavior.state = BottomSheetBehavior.STATE_EXPANDED
        sheetBehavior.skipCollapsed = true
        window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
    }

    private fun updatePassageBar() {
        binding.passageBar.background =
            GradientDrawable().apply {
                cornerRadius = 2.dpToPx.toFloat()
                setColor(selectedColor.argb)
            }
    }

    private fun setupColors() {
        val row = binding.colorRow
        row.removeAllViews()
        val primary = context.getResourceColor(R.attr.colorPrimary)
        NovelHighlightColors.entries.forEachIndexed { index, color ->
            val isSelected = color == selectedColor
            val item =
                LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER
                    contentDescription = context.getString(color.nameRes)
                    this.isSelected = isSelected
                    setOnClickListener {
                        selectedColor = color
                        updatePassageBar()
                        setupColors()
                    }
                }
            val card =
                MaterialCardView(context).apply {
                    radius = 20.dpToPx.toFloat()
                    cardElevation = 0f
                    setCardBackgroundColor(ColorStateList.valueOf(color.argb))
                    strokeWidth = if (isSelected) 3.dpToPx else 0
                    strokeColor = primary
                    isChecked = isSelected
                    isClickable = false
                    isFocusable = false
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                    addView(
                        ImageView(context).apply {
                            setImageResource(R.drawable.ic_check_24dp)
                            imageTintList = ColorStateList.valueOf(0x99000000.toInt())
                            visibility = if (isSelected) View.VISIBLE else View.GONE
                            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                        },
                        FrameLayout.LayoutParams(24.dpToPx, 24.dpToPx, Gravity.CENTER),
                    )
                }
            item.addView(card, LinearLayout.LayoutParams(40.dpToPx, 40.dpToPx))
            val params = LinearLayout.LayoutParams(48.dpToPx, 48.dpToPx)
            if (index > 0) params.marginStart = 8.dpToPx
            row.addView(item, params)
        }
    }
}
// 8SIX <--
