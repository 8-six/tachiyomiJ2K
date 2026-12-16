package eu.kanade.tachiyomi.core.designsystem.theme

private const val SPACIOUS_SCALE = 1f
private const val COMFORTABLE_SCALE = 0.75f
private const val COMPACT_SCALE = 0.5f

enum class ThemeDensity(
    val scale: Float,
) {
    SPACIOUS(SPACIOUS_SCALE),
    COMFORTABLE(COMFORTABLE_SCALE),
    COMPACT(COMPACT_SCALE),
    ;

    companion object {
        fun fromLevel(level: Int): ThemeDensity = entries.getOrElse(level) { SPACIOUS }
    }
}
