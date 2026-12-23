package eu.kanade.tachiyomi.data.backup

import android.app.Application
import android.widget.Toast
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.debug.DeviceVersions

/** J2K's toast before a backup or restore on a MIUI device whose MIUI optimization is off, where files may fail. */
@Inject
class MiuiBackupWarning(
    private val application: Application,
) {
    /** Call on the main thread, as every toast. */
    fun showIfNeeded() {
        if (DeviceVersions.isMiuiOptimizationDisabled()) {
            Toast.makeText(application, R.string.restore_miui_warning, Toast.LENGTH_LONG).show()
        }
    }
}
