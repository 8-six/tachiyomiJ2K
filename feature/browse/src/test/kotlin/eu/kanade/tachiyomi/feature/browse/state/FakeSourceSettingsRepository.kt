package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.domain.browse.SourceSettingChange
import eu.kanade.tachiyomi.domain.browse.SourceSettingItem

/** Settings of one source kept in memory; [isFailing] makes every read and write fail as a broken bridge does. */
class FakeSourceSettingsRepository(
    var settings: List<SourceSettingItem>?,
) : SourceSettingsRepository {
    val changes = mutableListOf<SourceSettingChange>()
    var isFailing = false
    var cookies = 0

    override suspend fun load(sourceId: Long): List<SourceSettingItem>? = settings.takeUnless { isFailing }

    override suspend fun apply(
        sourceId: Long,
        change: SourceSettingChange,
    ): List<SourceSettingItem>? {
        if (isFailing) return null

        changes += change
        settings = settings?.map { item -> item.changedBy(change) }

        return settings
    }

    override suspend fun clearCookies(sourceId: Long): Int = cookies.also { cookies = 0 }

    private fun SourceSettingItem.changedBy(change: SourceSettingChange): SourceSettingItem =
        when {
            key != change.key -> {
                this
            }

            this is SourceSettingItem.Switch && change is SourceSettingChange.Checked -> {
                copy(
                    isChecked = change.isChecked,
                )
            }

            this is SourceSettingItem.Select && change is SourceSettingChange.Selected -> {
                copy(value = change.value)
            }

            this is SourceSettingItem.MultiSelect && change is SourceSettingChange.MultiSelected -> {
                copy(
                    values = change.values,
                )
            }

            this is SourceSettingItem.EditText && change is SourceSettingChange.TextChanged -> {
                copy(text = change.text)
            }

            else -> {
                this
            }
        }
}
