package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.domain.browse.SourceSettingChange
import eu.kanade.tachiyomi.domain.browse.SourceSettingItem

/** Reads and stores the settings of an extension source or an LNReader plugin. Implementations never throw. */
interface SourceSettingsRepository {
    /** The settings of [sourceId], none when it has none, or null when it is gone or they could not be read. */
    suspend fun load(sourceId: Long): List<SourceSettingItem>?

    /**
     * Stores [change] and returns every setting as it is afterwards, since one change can enable, hide or reword
     * others; null when it could not be stored. A source that refuses the value returns its settings unchanged.
     */
    suspend fun apply(
        sourceId: Long,
        change: SourceSettingChange,
    ): List<SourceSettingItem>?

    /** Forgets the cookies of the site of [sourceId] and returns how many there were. */
    suspend fun clearCookies(sourceId: Long): Int
}
