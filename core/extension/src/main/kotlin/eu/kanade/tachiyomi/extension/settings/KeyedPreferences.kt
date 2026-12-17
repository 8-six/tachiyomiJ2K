package eu.kanade.tachiyomi.extension.settings

import androidx.preference.Preference
import androidx.preference.PreferenceGroup

/**
 * Every preference of [group] in screen order, categories included, with a key for each row. Preferences without
 * a key, such as categories and notes, get their position instead.
 */
internal fun keyedPreferences(group: PreferenceGroup): List<KeyedPreference> {
    val flat = mutableListOf<Preference>()

    collect(group = group, into = flat)

    return flat.mapIndexed { index, preference ->
        KeyedPreference(key = preference.key ?: "#$index", preference = preference)
    }
}

private fun collect(
    group: PreferenceGroup,
    into: MutableList<Preference>,
) {
    for (index in 0 until group.preferenceCount) {
        val preference = group.getPreference(index)

        into += preference

        if (preference is PreferenceGroup) collect(group = preference, into = into)
    }
}
