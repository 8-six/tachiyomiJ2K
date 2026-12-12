@file:Suppress("RestrictedApi")

package eu.kanade.tachiyomi.util.system

import android.content.Context
import android.os.Build
import android.view.ContextThemeWrapper
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.ColorUtils
import com.google.android.material.color.ColorResourcesOverride
import com.google.android.material.color.utilities.DynamicColor
import com.google.android.material.color.utilities.DynamicScheme
import com.google.android.material.color.utilities.Hct
import com.google.android.material.color.utilities.MaterialDynamicColors
import com.google.android.material.color.utilities.SchemeTonalSpot
import eu.kanade.tachiyomi.R
import timber.log.Timber

// 8SIX -->

/**
 * A whole Material 3 color scheme made from a manga's cover color, the way Android makes one from the wallpaper, so
 * everything opened from a manga page (sheets, menus, dialogs) takes the cover's colors and not only its accent.
 */
object CoverScheme {
    private val colors = MaterialDynamicColors()

    /** Whether [context]'s theme is dark, read from its surface so light themes in night mode count right too. */
    fun isDark(context: Context) = ColorUtils.calculateLuminance(context.getResourceColor(R.attr.colorSurface)) < 0.5

    fun scheme(
        accent: Int,
        dark: Boolean,
    ): DynamicScheme = SchemeTonalSpot(Hct.fromInt(accent), dark, 0.0)

    private fun DynamicScheme.argb(color: DynamicColor) = color.getArgb(this)

    /** The scheme for Compose, which needs nothing from resources and so works on every Android version. */
    fun compose(
        accent: Int,
        dark: Boolean,
    ): ColorScheme {
        val s = scheme(accent, dark)

        fun c(color: DynamicColor) = Color(s.argb(color))
        val base = if (dark) darkColorScheme() else lightColorScheme()
        return base.copy(
            primary = c(colors.primary()),
            onPrimary = c(colors.onPrimary()),
            primaryContainer = c(colors.primaryContainer()),
            onPrimaryContainer = c(colors.onPrimaryContainer()),
            inversePrimary = c(colors.inversePrimary()),
            secondary = c(colors.secondary()),
            onSecondary = c(colors.onSecondary()),
            secondaryContainer = c(colors.secondaryContainer()),
            onSecondaryContainer = c(colors.onSecondaryContainer()),
            tertiary = c(colors.tertiary()),
            onTertiary = c(colors.onTertiary()),
            tertiaryContainer = c(colors.tertiaryContainer()),
            onTertiaryContainer = c(colors.onTertiaryContainer()),
            background = c(colors.background()),
            onBackground = c(colors.onBackground()),
            surface = c(colors.surface()),
            onSurface = c(colors.onSurface()),
            surfaceVariant = c(colors.surfaceVariant()),
            onSurfaceVariant = c(colors.onSurfaceVariant()),
            surfaceTint = c(colors.surfaceTint()),
            inverseSurface = c(colors.inverseSurface()),
            inverseOnSurface = c(colors.inverseOnSurface()),
            outline = c(colors.outline()),
            outlineVariant = c(colors.outlineVariant()),
            surfaceBright = c(colors.surfaceBright()),
            surfaceDim = c(colors.surfaceDim()),
            surfaceContainerLowest = c(colors.surfaceContainerLowest()),
            surfaceContainerLow = c(colors.surfaceContainerLow()),
            surfaceContainer = c(colors.surfaceContainer()),
            surfaceContainerHigh = c(colors.surfaceContainerHigh()),
            surfaceContainerHighest = c(colors.surfaceContainerHighest()),
        )
    }

    /** The color sheets are drawn on, for the backgrounds that can't be themed below Android 11. */
    fun sheetBackground(
        accent: Int,
        dark: Boolean,
    ) = scheme(accent, dark).argb(colors.surfaceContainerLow())

    /**
     * [context] with the cover's colors for XML views: the `cover_scheme_*` color resources are replaced by the
     * scheme's and [R.style.ThemeOverlay_Tachiyomi_CoverScheme] maps the theme's colors to them. Replacing resources
     * needs Android 11; before that, or if anything fails, [context] is returned as it is.
     */
    fun wrap(
        context: Context,
        accent: Int?,
    ): Context {
        if (accent == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return context
        return try {
            val s = scheme(accent, isDark(context))
            val values =
                mapOf(
                    R.color.cover_scheme_primary to colors.primary(),
                    R.color.cover_scheme_on_primary to colors.onPrimary(),
                    R.color.cover_scheme_primary_container to colors.primaryContainer(),
                    R.color.cover_scheme_on_primary_container to colors.onPrimaryContainer(),
                    R.color.cover_scheme_inverse_primary to colors.inversePrimary(),
                    R.color.cover_scheme_secondary to colors.secondary(),
                    R.color.cover_scheme_on_secondary to colors.onSecondary(),
                    R.color.cover_scheme_secondary_container to colors.secondaryContainer(),
                    R.color.cover_scheme_on_secondary_container to colors.onSecondaryContainer(),
                    R.color.cover_scheme_tertiary to colors.tertiary(),
                    R.color.cover_scheme_on_tertiary to colors.onTertiary(),
                    R.color.cover_scheme_tertiary_container to colors.tertiaryContainer(),
                    R.color.cover_scheme_on_tertiary_container to colors.onTertiaryContainer(),
                    R.color.cover_scheme_surface to colors.surface(),
                    R.color.cover_scheme_on_surface to colors.onSurface(),
                    R.color.cover_scheme_surface_variant to colors.surfaceVariant(),
                    R.color.cover_scheme_on_surface_variant to colors.onSurfaceVariant(),
                    R.color.cover_scheme_surface_container_lowest to colors.surfaceContainerLowest(),
                    R.color.cover_scheme_surface_container_low to colors.surfaceContainerLow(),
                    R.color.cover_scheme_surface_container to colors.surfaceContainer(),
                    R.color.cover_scheme_surface_container_high to colors.surfaceContainerHigh(),
                    R.color.cover_scheme_surface_container_highest to colors.surfaceContainerHighest(),
                    R.color.cover_scheme_outline to colors.outline(),
                    R.color.cover_scheme_outline_variant to colors.outlineVariant(),
                    R.color.cover_scheme_background to colors.background(),
                    R.color.cover_scheme_on_background to colors.onBackground(),
                ).mapValues { (_, color) -> s.argb(color) }
            val replaced = ColorResourcesOverride.getInstance()?.wrapContextIfPossible(context, values) ?: return context
            ContextThemeWrapper(replaced, R.style.ThemeOverlay_Tachiyomi_CoverScheme).also {
                // The theme copied onto the recolored resources can come without some AppCompat/Material defaults
                // (list item heights used by dialog lists, the app's own attributes like mainActionBarSize); fill only what is
                // missing from the app's base theme
                it.theme.applyStyle(R.style.Theme_Tachiyomi, false)
            }
        } catch (e: Exception) {
            Timber.w(e, "Could not apply the cover's colors")
            context
        }
    }
}

/** A dialog drawn in a manga cover's colors, for what a manga page opens; plain [materialAlertDialog] without [accent]. */
fun Context.coverAlertDialog(accent: Int?) = CoverScheme.wrap(this, accent).materialAlertDialog()
// 8SIX <--
