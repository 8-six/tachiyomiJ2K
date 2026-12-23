package eu.kanade.tachiyomi.data.backup

import android.app.Application
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.shadows.ShadowSystemProperties
import org.robolectric.shadows.ShadowToast

@RunWith(RobolectricTestRunner::class)
class MiuiBackupWarningTest {
    private val application = RuntimeEnvironment.getApplication() as Application
    private val warning = MiuiBackupWarning(application)

    @Test
    fun `warns only on MIUI with its optimization off`() {
        ShadowSystemProperties.override(OPTIMIZATION, "false")
        warning.showIfNeeded()
        assertNull(ShadowToast.getTextOfLatestToast())

        ShadowSystemProperties.override(MIUI_VERSION, "V140")
        ShadowSystemProperties.override(OPTIMIZATION, "true")
        warning.showIfNeeded()
        assertNull(ShadowToast.getTextOfLatestToast())

        ShadowSystemProperties.override(OPTIMIZATION, "false")
        warning.showIfNeeded()
        assertEquals(
            "Backup/restore may not function properly if MIUI Optimization is disabled.",
            ShadowToast.getTextOfLatestToast(),
        )
    }

    private companion object {
        const val MIUI_VERSION = "ro.miui.ui.version.name"
        const val OPTIMIZATION = "persist.sys.miui_optimization"
    }
}
