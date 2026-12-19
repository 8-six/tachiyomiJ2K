package eu.kanade.tachiyomi.extension.settings

import androidx.preference.CheckBoxPreference
import androidx.preference.EditTextPreference
import androidx.preference.ListPreference
import androidx.preference.MultiSelectListPreference
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceScreen
import androidx.preference.SwitchPreferenceCompat
import eu.kanade.tachiyomi.source.ConfigurableSource
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage

/** A source whose settings screen uses the preference kinds extensions use, as extension code builds them. */
class SettingsTestSource(
    override val id: Long = 42L,
) : ConfigurableSource {
    override val name = "Settings"
    override val supportsLatest = false

    /** The value the change listener of the quality list refuses, as some extensions validate their input. */
    var refusedQuality: String? = null

    override suspend fun getPopularManga(page: Int): MangasPage = MangasPage(emptyList(), false)

    override suspend fun getLatestUpdates(page: Int): MangasPage = MangasPage(emptyList(), false)

    override suspend fun getSearchManga(
        page: Int,
        query: String,
        filters: FilterList,
    ): MangasPage = MangasPage(emptyList(), false)

    override fun setupPreferenceScreen(screen: PreferenceScreen) {
        val context = screen.context
        val category = PreferenceCategory(context).apply { title = "Reading" }
        val account =
            SwitchPreferenceCompat(context).apply {
                key = ACCOUNT
                title = "Use account"
                setDefaultValue(false)
            }

        screen.addPreference(category)
        category.addPreference(account)
        category.addPreference(
            EditTextPreference(context).apply {
                key = TOKEN
                title = "Token"
                summary = "Sent with every request"
            },
        )
        screen.addPreference(
            ListPreference(context).apply {
                key = QUALITY
                title = "Quality"
                entries = arrayOf("Original", "Data saver")
                entryValues = arrayOf("high", "low")
                summary = "%s"
                setDefaultValue("high")
                setOnPreferenceChangeListener { _, value -> value != refusedQuality }
            },
        )
        screen.addPreference(
            MultiSelectListPreference(context).apply {
                key = LANGUAGES
                title = "Languages"
                entries = arrayOf("English", "Spanish")
                entryValues = arrayOf("en", "es")
                setDefaultValue(setOf("en"))
            },
        )
        screen.addPreference(
            CheckBoxPreference(context).apply {
                key = SPLIT
                title = "Split tall images"
            },
        )
        // Depends on the account switch, so it is disabled until the switch is on.
        screen.findPreference<EditTextPreference>(TOKEN)?.dependency = ACCOUNT
    }

    companion object {
        const val ACCOUNT = "use_account"
        const val TOKEN = "token"
        const val QUALITY = "quality"
        const val LANGUAGES = "languages"
        const val SPLIT = "split"
    }
}
