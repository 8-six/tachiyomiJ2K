package eu.kanade.tachiyomi.core.designsystem.theme

import androidx.annotation.StringRes
import eu.kanade.tachiyomi.core.designsystem.R

enum class Themes(
    @StringRes val nameRes: Int,
    @StringRes val altNameRes: Int? = null,
    val isFollowingSystem: Boolean = true,
) {
    MONET(
        R.string.a_brighter_you,
        R.string.a_calmer_you,
    ),
    DEFAULT(
        R.string.white_theme,
        R.string.dark,
    ),
    SPRING_AND_DUSK(
        R.string.spring_blossom,
        R.string.midnight_dusk,
    ),
    STRAWBERRIES(
        R.string.strawberry_daiquiri,
        R.string.chocolate_strawberries,
    ),
    TEAL_AND_SAPPHIRE(
        R.string.teal_ocean,
        R.string.sapphire_dusk,
    ),
    LAVENDER(
        R.string.lavender,
        R.string.violet,
    ),
    TOKYO_NIGHT(
        R.string.tokyo_light,
        R.string.tokyo_night,
    ),
    TAKO(
        R.string.tako,
    ),
    YIN_AND_YANG(
        R.string.yang,
        R.string.yin,
    ),
    LIME(
        R.string.lime_time,
        R.string.flat_lime,
    ),
    YOTSUBA(
        R.string.yotsuba,
        isFollowingSystem = false,
    ),
    ;

    @StringRes
    val darkNameRes: Int =
        altNameRes ?: nameRes

    companion object {
        fun fromStorage(stored: String?): Themes? = entries.firstOrNull { it.name == stored }

        fun resolve(
            stored: String?,
            dynamicColorSupported: Boolean,
        ): Themes =
            fromStorage(stored)
                ?: if (dynamicColorSupported) MONET else DEFAULT
    }
}
