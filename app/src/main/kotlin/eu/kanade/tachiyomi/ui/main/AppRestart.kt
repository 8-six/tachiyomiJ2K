package eu.kanade.tachiyomi.ui.main

import android.content.Context
import android.content.Intent
import android.os.Process

/** Opens the app again in a new process, for what is only read at the start. Downloads go on in the new one. */
internal fun Context.restartApp() {
    val launcher = Intent(this, MainActivity::class.java).component

    startActivity(Intent.makeRestartActivityTask(launcher))
    Process.killProcess(Process.myPid())
}
