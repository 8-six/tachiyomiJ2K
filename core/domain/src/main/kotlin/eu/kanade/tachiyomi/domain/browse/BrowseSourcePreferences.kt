package eu.kanade.tachiyomi.domain.browse

/** Port of the preference writes of J2K's `BrowseController`. Each returns the new value to store. */
object BrowseSourcePreferences {
    private const val LAST_USED_LIMIT = 2

    private const val SEPARATOR = ':'

    private const val ENTRY_PARTS = 2

    fun togglePinned(
        pinnedIds: Set<String>,
        sourceId: Long,
    ): Set<String> = sourceId.toString().let { id -> if (id in pinnedIds) pinnedIds - id else pinnedIds + id }

    fun hide(
        hiddenIds: Set<String>,
        sourceId: Long,
    ): Set<String> = hiddenIds + sourceId.toString()

    fun unhide(
        hiddenIds: Set<String>,
        sourceId: Long,
    ): Set<String> = hiddenIds - sourceId.toString()

    /**
     * Null in incognito, where J2K records nothing. Local updates only the last source, as in J2K. Entries of
     * [lastUsedSources] are "id:epochMillis"; malformed ones are dropped, where J2K crashes on a bad timestamp.
     */
    fun recordLastUsed(
        lastUsedSources: Set<String>,
        sourceId: Long,
        nowMillis: Long,
        isLocal: Boolean,
        isIncognito: Boolean,
    ): LastUsedUpdate? =
        when {
            isIncognito -> {
                null
            }

            isLocal -> {
                LastUsedUpdate(lastSourceId = sourceId, lastUsedSources = lastUsedSources)
            }

            else -> {
                LastUsedUpdate(
                    lastSourceId = sourceId,
                    lastUsedSources =
                        withEntry(
                            lastUsedSources = lastUsedSources,
                            sourceId = sourceId,
                            nowMillis = nowMillis,
                        ),
                )
            }
        }

    private fun withEntry(
        lastUsedSources: Set<String>,
        sourceId: Long,
        nowMillis: Long,
    ): Set<String> =
        lastUsedSources
            .asSequence()
            .filterNot { it.startsWith("$sourceId$SEPARATOR") }
            .plus("$sourceId$SEPARATOR$nowMillis")
            .mapNotNull { entry -> entry.timestamp()?.let { entry to it } }
            .sortedByDescending { (_, timestamp) -> timestamp }
            .take(LAST_USED_LIMIT)
            .map { (entry, _) -> entry }
            .toSet()

    private fun String.timestamp(): Long? {
        val parts = split(SEPARATOR)

        return if (parts.size == ENTRY_PARTS) parts.last().toLongOrNull() else null
    }
}
