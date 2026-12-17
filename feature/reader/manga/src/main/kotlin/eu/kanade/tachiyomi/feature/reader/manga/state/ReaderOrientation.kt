package eu.kanade.tachiyomi.feature.reader.manga.state

import android.content.pm.ActivityInfo

/**
 * J2K's `OrientationType`, stored in bits 3 to 5 of a work's `viewer_flags` and in the default orientation
 * preference.
 */
enum class ReaderOrientation(
    val prefValue: Int,
    val activityOrientation: Int,
) {
    FREE(prefValue = 1, activityOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED),
    PORTRAIT(prefValue = 2, activityOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT),
    LANDSCAPE(prefValue = 3, activityOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE),
    LOCKED_PORTRAIT(prefValue = 4, activityOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT),
    LOCKED_LANDSCAPE(prefValue = 5, activityOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE),
    ;

    val flagValue: Int
        get() = prefValue shl SHIFT

    companion object {
        private const val SHIFT = 3
        const val MASK = 7 shl SHIFT

        fun fromFlag(flag: Int): ReaderOrientation? =
            entries.firstOrNull { orientation -> orientation.flagValue == flag and MASK }

        /** The work's own orientation, else [defaultFlag]; J2K falls back to a free orientation. */
        fun resolve(
            viewerFlags: Int,
            defaultFlag: Int,
        ): ReaderOrientation = fromFlag(viewerFlags) ?: fromFlag(defaultFlag) ?: FREE

        fun withOrientation(
            viewerFlags: Int,
            orientation: ReaderOrientation?,
        ): Int = viewerFlags and MASK.inv() or (orientation?.flagValue ?: 0)
    }
}
