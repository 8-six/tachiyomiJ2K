package eu.kanade.tachiyomi.widget.preference

import android.app.Activity
import android.content.Context
import android.util.AttributeSet
import androidx.core.content.edit
import androidx.preference.PreferenceViewHolder
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import eu.kanade.tachiyomi.R

class IntListMatPreference
    @JvmOverloads
    constructor(
        activity: Activity?,
        context: Context,
        attrs: AttributeSet? = null,
    ) : MatPreference(activity, context, attrs) {
        var entryValues: List<Int> = emptyList()
        var entryRange: IntRange
            get() = 0..0
            set(value) {
                entryValues = value.toList()
            }
        var entriesRes: Array<Int>
            get() = emptyArray()
            set(value) {
                entries = value.map { context.getString(it) }
            }
        private var defValue: Int = 0
        var entries: List<String> = emptyList()
        var customSelectedValue: Int? = null

        override var customSummaryProvider: SummaryProvider<MatPreference>? =
            SummaryProvider<MatPreference> {
                val index = entryValues.indexOf(sharedPreferences?.getInt(key, defValue) ?: defValue)
                if (entries.isEmpty() || index == -1) {
                    ""
                } else {
                    entries[index]
                }
            }

        override fun onSetInitialValue(defaultValue: Any?) {
            super.onSetInitialValue(defaultValue)
            defValue = defaultValue?.toString()?.toIntOrNull() ?: defValue
        }

        // 8SIX -->
        private val selectedIndex get() = entryValues.indexOf(customSelectedValue ?: sharedPreferences?.getInt(key, defValue))
        private val isSegmented get() = layoutResource == R.layout.preference_m3_segmented

        override fun onAttached() {
            super.onAttached()
            if (ChoicePreferenceUi.isSegmentable(entries)) layoutResource = R.layout.preference_m3_segmented
        }

        override fun onBindViewHolder(holder: PreferenceViewHolder) {
            super.onBindViewHolder(holder)
            if (isSegmented) ChoicePreferenceUi.bindSegments(holder, entries, selectedIndex, isEnabled, ::pick)
        }

        override fun onClick() {
            if (isSegmented) return
            val activity = activity ?: return super.onClick()
            ChoicePreferenceUi.showSheet(activity, dialogTitleRes?.let(context::getString) ?: title, entries, selectedIndex, ::pick)
        }

        private fun pick(pos: Int) {
            val value = entryValues.getOrNull(pos) ?: return
            if (key != null) {
                sharedPreferences?.edit { putInt(key, value) }
            }
            callChangeListener(value)
            notifyChanged()
        }
        // 8SIX <--

        override fun dialog(): MaterialAlertDialogBuilder =
            super.dialog().apply {
                val default = entryValues.indexOf(customSelectedValue ?: sharedPreferences?.getInt(key, defValue))
                setSingleChoiceItems(entries.toTypedArray(), default) { dialog, pos ->
                    val value = entryValues[pos]
                    if (key != null) {
                        sharedPreferences?.edit { putInt(key, value) }
                    }
                    callChangeListener(value)
                    notifyChanged()
                    dialog.dismiss()
                }
            }
    }
