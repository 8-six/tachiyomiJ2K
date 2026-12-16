package eu.kanade.tachiyomi.core.designsystem.theme

private const val ROUNDED_SCALE = 1f
private const val MORE_ROUNDED_SCALE = 1.5f
private const val SQUARE_SCALE = 0f

enum class ThemeCorners(
    val scale: Float,
) {
    ROUNDED(ROUNDED_SCALE),
    MORE_ROUNDED(MORE_ROUNDED_SCALE),
    SQUARE(SQUARE_SCALE),
    ;

    companion object {
        fun fromLevel(level: Int): ThemeCorners = entries.getOrElse(level) { ROUNDED }
    }
}
