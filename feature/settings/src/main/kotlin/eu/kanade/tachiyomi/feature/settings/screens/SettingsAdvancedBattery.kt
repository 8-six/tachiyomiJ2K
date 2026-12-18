package eu.kanade.tachiyomi.feature.settings.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.provider.Settings

/**
 * Opens the system list of apps whose battery optimization is off. J2K asked for this app directly with
 * ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, which needs a permission the manifest does not hold; the list needs
 * none. Returns false when the optimization is already off, as J2K then only says so.
 */
internal fun Context.openBatterySettings(): Boolean {
    val power = getSystemService(PowerManager::class.java)

    if (power?.isIgnoringBatteryOptimizations(packageName) == true) return false

    try {
        startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
    } catch (_: ActivityNotFoundException) {
        // Some vendor builds drop the page; the row then does nothing, like J2K on such devices.
    }

    return true
}

internal const val DONT_KILL_MY_APP_URL = "https://dontkillmyapp.com/"
