package eu.kanade.tachiyomi.data.library.update

/** Lets one call through per [intervalMillis]; a progress notification posted for every work would flood the system. */
class NotificationThrottle(
    private val intervalMillis: Long,
    private val now: () -> Long,
) {
    private var lastMillis: Long? = null

    @Synchronized
    fun allows(): Boolean {
        val time = now()
        val last = lastMillis
        val isAllowed = last == null || time - last >= intervalMillis

        if (isAllowed) lastMillis = time

        return isAllowed
    }

    @Synchronized
    fun reset() {
        lastMillis = null
    }
}
