package eu.kanade.tachiyomi.feature.reader.manga.state

/** J2K's automation settings in the units one frame needs. */
data class AutomationConfig(
    val scrollPixelsPerSecond: Float,
    val flipIntervalMillis: Long,
    val limitMillis: Long,
) {
    companion object {
        // J2K scrolls 20 dp a second for each step of `pref_reader_auto_scroll_speed`.
        private const val SPEED_STEP_DP = 20
        private const val MILLIS_PER_SECOND = 1_000L
        private const val MILLIS_PER_MINUTE = 60_000L

        fun from(
            settings: MangaReaderSettings,
            density: Float,
        ): AutomationConfig =
            AutomationConfig(
                scrollPixelsPerSecond = settings.autoScrollSpeed * SPEED_STEP_DP * density,
                flipIntervalMillis = settings.autoFlipInterval.coerceAtLeast(1) * MILLIS_PER_SECOND,
                limitMillis = settings.automationDuration * MILLIS_PER_MINUTE,
            )
    }
}
