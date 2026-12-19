package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.domain.browse.SourceSettingChange
import eu.kanade.tachiyomi.domain.browse.SourceSettingItem

/** Reads and stores the settings of an extension source or an LNReader plugin. Implementations never throw. */
interface SourceSettingsRepository {
    /** The settings of [sourceId], or null when the source is gone or its settings could not be read. */
    suspend fun load(sourceId: Long): List<SourceSettingItem>?

    /**
     * Stores [change] and returns every setting as it is afterwards, since one change can enable, hide or reword
     * others; null when it could not be stored. A source that refuses the value returns its settings unchanged.
     */
    suspend fun apply(
        sourceId: Long,
        change: SourceSettingChange,
    ): List<SourceSettingItem>?
}
