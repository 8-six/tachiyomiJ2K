package eu.kanade.tachiyomi.ui.main

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceKeys
import kotlin.math.roundToInt

private const val FULL_SCALE = 100

/** This app's own display size: the system density times the percent picked in Appearance. */
object DisplayScale {
    fun wrapBaseContext(newBase: Context): Context {
        val percent = AndroidPreferenceStore(newBase).getInt(PreferenceKeys.DISPLAY_SCALE, FULL_SCALE).get()

        if (percent == FULL_SCALE) return newBase

        val configuration = Configuration(newBase.resources.configuration)

        configuration.densityDpi = scaled(configuration.densityDpi, percent)

        return newBase.createConfigurationContext(configuration)
    }

    /** Recreates [activity] when it was built with another density than [percent] asks for. */
    fun recreateIfNeeded(
        activity: Activity,
        percent: Int,
    ) {
        val system = activity.applicationContext.resources.configuration.densityDpi

        if (activity.resources.configuration.densityDpi != scaled(system, percent)) activity.recreate()
    }

    private fun scaled(
        densityDpi: Int,
        percent: Int,
    ): Int = (densityDpi * percent / FULL_SCALE.toFloat()).roundToInt()
}
