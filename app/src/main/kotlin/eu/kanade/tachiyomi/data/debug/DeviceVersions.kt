package eu.kanade.tachiyomi.data.debug

import android.annotation.SuppressLint
import android.os.Build

/**
 * J2K's DeviceUtil lookups that the debug info page shows: the OneUI version on Samsung devices and the MIUI major
 * version on MIUI devices. Each is null on other devices and when the device does not expose it.
 */
internal object DeviceVersions {
    private const val ONE_UI_FIELD = "SEM_PLATFORM_INT"
    private const val ONE_UI_OFFSET = 90_000
    private const val VERSION_MAJOR_DIVISOR = 10_000
    private const val VERSION_MINOR_DIVISOR = 100
    private const val ONE_UI_FALLBACK = "1.0"
    private const val MIUI_VERSION_PROPERTY = "ro.miui.ui.version.name"

    @get:SuppressLint("PrivateApi") // J2K reads Samsung's OneUI version from this hidden system field.
    val oneUiVersion: String?
        get() =
            try {
                val field = Build.VERSION::class.java.getDeclaredField(ONE_UI_FIELD)
                val value = field.getInt(null) - ONE_UI_OFFSET

                if (value < 0) ONE_UI_FALLBACK else formatOneUiVersion(value)
            } catch (_: ReflectiveOperationException) {
                null
            } catch (_: SecurityException) {
                null
            }

    private val isMiui: Boolean by lazy {
        systemProperty(MIUI_VERSION_PROPERTY)?.isNotEmpty() == true
    }

    val miuiVersion: String? by lazy {
        if (!isMiui) {
            null
        } else {
            Build.VERSION.INCREMENTAL
                .substringBefore('.')
                .trimStart('V')
                .toIntOrNull()
                ?.toString()
        }
    }

    @SuppressLint("PrivateApi") // J2K reads the MIUI version name from hidden SystemProperties.
    private fun systemProperty(key: String): String? =
        try {
            val get = Class.forName("android.os.SystemProperties").getDeclaredMethod("get", String::class.java)

            get.invoke(null, key) as? String
        } catch (_: ReflectiveOperationException) {
            null
        } catch (_: SecurityException) {
            null
        }

    private fun formatOneUiVersion(value: Int): String {
        val major = value / VERSION_MAJOR_DIVISOR
        val minor = value % VERSION_MAJOR_DIVISOR / VERSION_MINOR_DIVISOR

        return "$major.$minor"
    }
}
