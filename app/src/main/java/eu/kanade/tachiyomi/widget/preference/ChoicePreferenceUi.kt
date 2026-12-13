package eu.kanade.tachiyomi.widget.preference

import android.app.Activity
import android.view.LayoutInflater
import androidx.core.view.isVisible
import androidx.preference.PreferenceViewHolder
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.databinding.ChoiceBottomSheetBinding
import eu.kanade.tachiyomi.databinding.ChoiceSheetRowBinding
import eu.kanade.tachiyomi.util.system.getResourceColor
import eu.kanade.tachiyomi.util.view.setBottomEdge
import eu.kanade.tachiyomi.widget.E2EBottomSheetDialog

/**
 * How a "pick one" preference is shown: two or three short options as segmented buttons under the title, more
 * options in a bottom sheet with radio rows.
 */
object ChoicePreferenceUi {
    private const val MAX_SEGMENT_LENGTH = 14
    private const val MAX_SEGMENTS_LENGTH = 30

    fun isSegmentable(entries: List<CharSequence>): Boolean =
        entries.size in 2..3 &&
            entries.all { it.length <= MAX_SEGMENT_LENGTH } &&
            entries.sumOf { it.length } <= MAX_SEGMENTS_LENGTH

    fun bindSegments(
        holder: PreferenceViewHolder,
        entries: List<CharSequence>,
        selected: Int,
        enabled: Boolean,
        onPick: (Int) -> Unit,
    ) {
        val group = holder.findViewById(R.id.segmented_group) as? MaterialButtonToggleGroup ?: return
        // The selected button already says what is picked
        holder.findViewById(android.R.id.summary)?.isVisible = false
        val buttons = listOf(R.id.segment_0, R.id.segment_1, R.id.segment_2).map { holder.findViewById(it) as MaterialButton }
        group.clearOnButtonCheckedListeners()
        buttons.forEachIndexed { index, button ->
            val entry = entries.getOrNull(index)
            button.isVisible = entry != null
            button.text = entry
            button.isEnabled = enabled
            button.isChecked = index == selected
            button.icon = if (index == selected) button.context.getDrawable(R.drawable.ic_check_24dp) else null
        }
        group.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val index = buttons.indexOfFirst { it.id == checkedId }
            buttons.forEachIndexed { i, button ->
                button.icon = if (i == index) button.context.getDrawable(R.drawable.ic_check_24dp) else null
            }
            if (index != selected) onPick(index)
        }
    }

    fun showSheet(
        activity: Activity,
        title: CharSequence?,
        entries: List<CharSequence>,
        selected: Int,
        onPick: (Int) -> Unit,
    ) {
        ChoiceBottomSheet(activity, title, entries, selected, onPick).show()
    }

    private class ChoiceBottomSheet(
        activity: Activity,
        title: CharSequence?,
        entries: List<CharSequence>,
        selected: Int,
        onPick: (Int) -> Unit,
    ) : E2EBottomSheetDialog<ChoiceBottomSheetBinding>(activity) {
        override fun createBinding(inflater: LayoutInflater) = ChoiceBottomSheetBinding.inflate(inflater)

        init {
            binding.title.text = title
            binding.title.isVisible = !title.isNullOrBlank()
            val inflater = LayoutInflater.from(context)
            entries.forEachIndexed { index, entry ->
                val row = ChoiceSheetRowBinding.inflate(inflater, binding.choices, false)
                row.label.text = entry
                row.radio.isChecked = index == selected
                if (index == selected) {
                    row.label.setTextColor(context.getResourceColor(R.attr.colorPrimary))
                }
                row.root.isSelected = index == selected
                row.root.setOnClickListener {
                    if (index != selected) onPick(index)
                    dismiss()
                }
                binding.choices.addView(row.root)
            }
            setBottomEdge(binding.choices, activity)
            // Long lists open fully, so every option can be reached with one scroll
            sheetBehavior.skipCollapsed = true
            sheetBehavior.state = com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED
        }
    }
}
