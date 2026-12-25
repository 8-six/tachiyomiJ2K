package eu.kanade.tachiyomi.domain.library.update

import eu.kanade.tachiyomi.core.domain.WorkKey

/** Reads works from their sources. A call throws when the source fails; nothing is cached here. */
interface LibraryUpdateSource {
    /** Whether the source behind [sourceId] is installed and can be asked. */
    fun isAvailable(sourceId: Long): Boolean

    /** Whether asking the source much may get the user blocked; false for J2K's `UnmeteredSource` servers. */
    fun isMetered(sourceId: Long): Boolean = true

    /** The source's name for messages, or null when it is missing. */
    fun sourceName(sourceId: Long): String?

    /** The source's language code, or null when it is missing or has none. */
    fun sourceLanguage(sourceId: Long): String? = null

    suspend fun details(key: WorkKey): SourceWorkDetails

    /** The full chapter list, newest first as the source gives it. */
    suspend fun chapters(key: WorkKey): List<SourceChapter>

    /**
     * Details and chapters from one call, or null when the source answers them apart. Newer extensions read both from
     * one page and refuse two calls for the same work at once, so ask here before [details] and [chapters].
     */
    suspend fun together(key: WorkKey): SourceWorkUpdate? = null
}
