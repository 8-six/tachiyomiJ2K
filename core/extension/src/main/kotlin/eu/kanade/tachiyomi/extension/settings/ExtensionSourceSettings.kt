package eu.kanade.tachiyomi.extension.settings

import android.annotation.SuppressLint
import android.content.Context
import androidx.preference.EditTextPreference
import androidx.preference.ListPreference
import androidx.preference.MultiSelectListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceManager
import androidx.preference.PreferenceScreen
import androidx.preference.TwoStatePreference
import eu.kanade.tachiyomi.domain.browse.SourceSettingChange
import eu.kanade.tachiyomi.domain.browse.SourceSettingItem
import eu.kanade.tachiyomi.extension.extensionCall
import eu.kanade.tachiyomi.source.ConfigurableSource
import eu.kanade.tachiyomi.source.preferenceKey

/**
 * An extension source's own settings screen (`setupPreferenceScreen`), built on the `source_<id>` preferences that
 * the source reads, as J2K's extension details screen does, and shown as rows. Not thread safe: call it from the
 * main thread, since extension code builds Android preferences and may expect a looper.
 */
class ExtensionSourceSettings(
    private val context: Context,
) {
    // A screen keeps the listeners the source attached, so it is built once per loaded source.
    private val screens = HashMap<Long, Pair<ConfigurableSource, PreferenceScreen>>()

    fun items(source: ConfigurableSource): List<SourceSettingItem> =
        keyedPreferences(screen(source)).map { preference -> preference.toItem() }

    /** Sets the value through the preference, so the source's change listener can refuse or react to it. */
    fun apply(
        source: ConfigurableSource,
        change: SourceSettingChange,
    ): List<SourceSettingItem> {
        val preference = keyedPreferences(screen(source)).firstOrNull { keyed -> keyed.key == change.key }?.preference

        if (preference != null && preference.isEnabled) set(preference = preference, change = change)

        return items(source)
    }

    private fun screen(source: ConfigurableSource): PreferenceScreen {
        val cached = screens[source.id]

        if (cached != null && cached.first === source) return cached.second

        val screen = newScreen(source)

        extensionCall { source.setupPreferenceScreen(screen) }
        screens[source.id] = source to screen

        return screen
    }

    // The manager is how a fragment-less host builds a screen; J2K built it the same way. Lint marks its constructor
    // as internal to androidx, though it is public and stable since preference 1.1.
    @SuppressLint("RestrictedApi")
    private fun newScreen(source: ConfigurableSource): PreferenceScreen {
        val manager = PreferenceManager(context)

        // Set before the screen exists: preferences read their stored value when they are added to it.
        manager.sharedPreferencesName = source.preferenceKey()
        manager.sharedPreferencesMode = Context.MODE_PRIVATE

        val screen = manager.createPreferenceScreen(context)

        // Dependencies between preferences are looked up through the manager's screen.
        manager.setPreferences(screen)

        return screen
    }

    private fun set(
        preference: Preference,
        change: SourceSettingChange,
    ) {
        when (change) {
            is SourceSettingChange.Checked -> {
                (preference as? TwoStatePreference)?.let { pref -> check(pref, change) }
            }

            is SourceSettingChange.Selected -> {
                (preference as? ListPreference)?.let { pref -> select(pref, change) }
            }

            is SourceSettingChange.MultiSelected -> {
                (preference as? MultiSelectListPreference)?.let { pref -> selectMany(pref, change) }
            }

            is SourceSettingChange.TextChanged -> {
                (preference as? EditTextPreference)?.let { pref -> edit(pref, change) }
            }
        }
    }

    private fun check(
        preference: TwoStatePreference,
        change: SourceSettingChange.Checked,
    ) {
        if (preference.callChangeListener(change.isChecked)) preference.isChecked = change.isChecked
    }

    private fun select(
        preference: ListPreference,
        change: SourceSettingChange.Selected,
    ) {
        if (preference.findIndexOfValue(change.value) >= 0 && preference.callChangeListener(change.value)) {
            preference.value = change.value
        }
    }

    private fun selectMany(
        preference: MultiSelectListPreference,
        change: SourceSettingChange.MultiSelected,
    ) {
        // Only values the list offers, as the platform dialog could produce.
        val values = change.values.filterTo(HashSet()) { value -> preference.findIndexOfValue(value) >= 0 }

        if (preference.callChangeListener(values)) preference.values = values
    }

    private fun edit(
        preference: EditTextPreference,
        change: SourceSettingChange.TextChanged,
    ) {
        if (preference.callChangeListener(change.text)) preference.text = change.text
    }
}
