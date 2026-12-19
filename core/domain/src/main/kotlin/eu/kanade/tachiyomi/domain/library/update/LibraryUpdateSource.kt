package eu.kanade.tachiyomi.domain.library.update

import eu.kanade.tachiyomi.core.domain.WorkKey

/** Reads works from their sources. A call throws when the source fails; nothing is cached here. */
interface LibraryUpdateSource {
    /** Whether the source behind [sourceId] is installed and can be asked. */
    fun isAvailable(sourceId: Long): Boolean

    /** The source's name for messages, or null when it is missing. */
    fun sourceName(sourceId: Long): String?

    suspend fun details(key: WorkKey): SourceWorkDetails

    /** The full chapter list, newest first as the source gives it. */
    suspend fun chapters(key: WorkKey): List<SourceChapter>
}
