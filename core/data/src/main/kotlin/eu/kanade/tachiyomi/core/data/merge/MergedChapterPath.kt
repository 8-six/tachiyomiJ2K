package eu.kanade.tachiyomi.core.data.merge

import eu.kanade.tachiyomi.core.domain.WorkKey

/**
 * A merged work's chapter keeps where it came from in its path, `sourceId \n memberPath \n chapterPath`, as J2K's
 * `MergedChapterUrl` does: the member is named by its key, not a row id, so the path survives a restore. Paths hold no
 * line break.
 */
object MergedChapterPath {
    private const val SEPARATOR = '\n'
    private const val PARTS = 3

    /** The member work and the chapter's own path in it. */
    data class Origin(
        val memberKey: WorkKey,
        val chapterPath: String,
    )

    fun encode(
        memberKey: WorkKey,
        chapterPath: String,
    ): String = "${memberKey.sourceId}$SEPARATOR${memberKey.path}$SEPARATOR$chapterPath"

    fun decode(path: String): Origin? {
        val parts = path.split(SEPARATOR, limit = PARTS)
        val sourceId = parts.firstOrNull()?.toLongOrNull()

        return if (parts.size == PARTS && sourceId != null) {
            Origin(memberKey = WorkKey(sourceId = sourceId, path = parts[1]), chapterPath = parts[2])
        } else {
            null
        }
    }

    /**
     * Where a chapter of [workKey] is read or downloaded from: the member and its own path for a merged work's
     * chapter, as J2K's MergedSource forwards pages, else the work and path unchanged.
     */
    fun resolve(
        workKey: WorkKey,
        chapterPath: String,
    ): Origin =
        decode(chapterPath)?.takeIf { workKey.sourceId == MERGED_SOURCE_ID }
            ?: Origin(memberKey = workKey, chapterPath = chapterPath)
}
