package eu.kanade.tachiyomi.data.backup

/**
 * Lets through the first and last work and at most one update per [intervalMillis] between them: the system drops
 * a notification that updates many times a second, so J2K's per-work update would freeze it on large libraries.
 */
class RestoreProgressThrottle(
    private val intervalMillis: Long = 250L,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private var lastShown = Long.MIN_VALUE

    fun shouldShow(
        done: Int,
        total: Int,
    ): Boolean {
        val now = clock()
        val isEdge = done <= 1 || done >= total
        val isDue = lastShown == Long.MIN_VALUE || now - lastShown >= intervalMillis

        if (!isEdge && !isDue) return false

        lastShown = now

        return true
    }
}
