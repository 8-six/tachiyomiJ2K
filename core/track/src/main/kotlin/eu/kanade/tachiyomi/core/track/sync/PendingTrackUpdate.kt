package eu.kanade.tachiyomi.core.track.sync

import eu.kanade.tachiyomi.core.domain.WorkKey

/** One waiting tracker update: [chapter] read on tracker [syncId] for the work [key]. */
data class PendingTrackUpdate(
    val key: WorkKey,
    val syncId: Int,
    val chapter: Float,
) {
    /** `syncId:chapter:sourceId:path`, the path last since it may hold colons itself. */
    fun toEntry(): String = "$syncId:$chapter:${key.sourceId}:${key.path}"

    companion object {
        private const val PARTS = 4

        /**
         * Null for an entry it can't read, such as J2K's `mangaId:syncId:chapter`, whose ids are another database's.
         */
        fun decode(entry: String): PendingTrackUpdate? {
            val parts = entry.split(':', limit = PARTS)
            val syncId = parts.getOrNull(0)?.toIntOrNull()
            val chapter = parts.getOrNull(1)?.toFloatOrNull()
            val key = workKey(parts)

            return if (syncId == null || chapter == null || key == null) {
                null
            } else {
                PendingTrackUpdate(key = key, syncId = syncId, chapter = chapter)
            }
        }

        private fun workKey(parts: List<String>): WorkKey? {
            val sourceId = parts.getOrNull(2)?.toLongOrNull()
            val path = parts.getOrNull(PARTS - 1)

            return if (sourceId == null || path.isNullOrEmpty()) null else WorkKey(sourceId = sourceId, path = path)
        }
    }
}
