package eu.kanade.tachiyomi.core.preferences

import android.annotation.SuppressLint
import android.os.Build
import java.util.Locale

// Mirrors com.google.android.material.color.DynamicColors.isDynamicColorAvailable() in Material
// 1.14.0: API < 31 is false, API >= 33 is true, and API 31-32 uses the OEM allowlist with
// Samsung gated on One UI >= 4.1.
internal object DynamicColorSupport {
    private const val SAMSUNG_ONE_UI_MIN_VERSION = 40_100L

    private const val SAMSUNG = "samsung"

    private val SUPPORTED_MANUFACTURERS =
        setOf(
            "fcnt",
            "google",
            "hmd global",
            "infinix",
            "infinix mobility limited",
            "itel",
            "kyocera",
            "lenovo",
            "lge",
            "meizu",
            "motorola",
            "nothing",
            "oneplus",
            "oppo",
            "realme",
            "robolectric",
            "samsung",
            "sharp",
            "shift",
            "sony",
            "tcl",
            "tecno",
            "tecno mobile limited",
            "vivo",
            "wingtech",
            "xiaomi",
        )

    private val SUPPORTED_BRANDS = setOf("asus", "jio")

    fun isAvailable(
        sdkInt: Int = Build.VERSION.SDK_INT,
        manufacturer: String = Build.MANUFACTURER,
        brand: String = Build.BRAND,
        samsungOneUiVersion: Long = readSamsungOneUiVersion(),
    ): Boolean =
        when {
            sdkInt < Build.VERSION_CODES.S -> false
            sdkInt >= Build.VERSION_CODES.TIRAMISU -> true
            else -> isSupportedOem(manufacturer, brand, samsungOneUiVersion)
        }

    private fun isSupportedOem(
        manufacturer: String,
        brand: String,
        samsungOneUiVersion: Long,
    ): Boolean {
        val manufacturerKey = manufacturer.lowercase(Locale.ROOT)

        if (manufacturerKey in SUPPORTED_MANUFACTURERS) {
            return manufacturerKey != SAMSUNG || samsungOneUiVersion >= SAMSUNG_ONE_UI_MIN_VERSION
        }

        return brand.lowercase(Locale.ROOT) in SUPPORTED_BRANDS
    }

    @SuppressLint("DiscouragedPrivateApi") // Material 1.14.0 reads One UI's version through this hidden Build method.
    private fun readSamsungOneUiVersion(): Long =
        try {
            val getLong = Build::class.java.getDeclaredMethod("getLong", String::class.java)

            getLong.isAccessible = true
            getLong.invoke(null, "ro.build.version.oneui") as? Long ?: -1L
        } catch (_: ReflectiveOperationException) {
            -1L
        } catch (_: SecurityException) {
            -1L
        }
}
