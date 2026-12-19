package eu.kanade.tachiyomi.extension.settings

import androidx.preference.CheckBoxPreference
import androidx.preference.EditTextPreference
import androidx.preference.ListPreference
import androidx.preference.MultiSelectListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceGroup
import androidx.preference.TwoStatePreference
import eu.kanade.tachiyomi.domain.browse.SourceSettingItem
import eu.kanade.tachiyomi.domain.browse.SourceSettingOption

/** A preference of a source's screen under the key its row uses. */
internal class KeyedPreference(
    val key: String,
    val preference: Preference,
) {
    private val title: String get() = preference.title?.toString().orEmpty()
    private val summary: String? get() = preference.summary?.toString()

    fun toItem(): SourceSettingItem =
        when (val pref = preference) {
            is CheckBoxPreference -> {
                SourceSettingItem.Checkbox(
                    key = key,
                    title = title,
                    isChecked = pref.isChecked,
                    summary = summary,
                    isEnabled = pref.isEnabled,
                    isVisible = pref.isVisible,
                )
            }

            is TwoStatePreference -> {
                SourceSettingItem.Switch(
                    key = key,
                    title = title,
                    isChecked = pref.isChecked,
                    summary = summary,
                    isEnabled = pref.isEnabled,
                    isVisible = pref.isVisible,
                )
            }

            is ListPreference -> {
                select(pref)
            }

            is MultiSelectListPreference -> {
                multiSelect(pref)
            }

            is EditTextPreference -> {
                editText(pref)
            }

            // A category reads as disabled, but it is a heading, not a setting the source turned off.
            is PreferenceGroup -> {
                text().copy(isEnabled = true)
            }

            else -> {
                text()
            }
        }

    private fun select(pref: ListPreference): SourceSettingItem {
        val options = options(entries = pref.entries, values = pref.entryValues)

        return SourceSettingItem.Select(
            key = key,
            title = title,
            options = options,
            value = pref.value?.takeIf { selected -> options.any { option -> option.value == selected } },
            summary = summary,
            isEnabled = pref.isEnabled,
            isVisible = pref.isVisible,
        )
    }

    private fun multiSelect(pref: MultiSelectListPreference): SourceSettingItem =
        SourceSettingItem.MultiSelect(
            key = key,
            title = title,
            options = options(entries = pref.entries, values = pref.entryValues),
            values = pref.values.orEmpty(),
            summary = summary,
            isEnabled = pref.isEnabled,
            isVisible = pref.isVisible,
        )

    private fun editText(pref: EditTextPreference): SourceSettingItem =
        SourceSettingItem.EditText(
            key = key,
            title = title,
            text = pref.text.orEmpty(),
            summary = summary,
            isEnabled = pref.isEnabled,
            isVisible = pref.isVisible,
        )

    private fun text(): SourceSettingItem.Text =
        SourceSettingItem.Text(
            key = key,
            title = title,
            summary = summary,
            isEnabled = preference.isEnabled,
            isVisible = preference.isVisible,
        )

    private fun options(
        entries: Array<CharSequence>?,
        values: Array<CharSequence>?,
    ): List<SourceSettingOption> =
        entries
            .orEmpty()
            .asSequence()
            .zip(values.orEmpty().asSequence())
            .map { (label, value) -> SourceSettingOption(label = label.toString(), value = value.toString()) }
            .toList()
}
