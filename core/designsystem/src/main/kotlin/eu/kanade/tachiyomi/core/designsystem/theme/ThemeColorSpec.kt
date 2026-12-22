package eu.kanade.tachiyomi.core.designsystem.theme

/** The Material color specification a generated palette follows. */
enum class ThemeColorSpec {
    SPEC_2021,
    SPEC_2025,
    ;

    companion object {
        fun fromLevel(level: Int): ThemeColorSpec = entries.getOrNull(level) ?: SPEC_2021
    }
}
