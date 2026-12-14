package eu.kanade.tachiyomi.extension

import android.content.Intent

/** Lets the user open the system install confirmation when the system does not allow the direct launch. */
interface InstallConfirmationNotifier {
    /** Posts a high-priority notification whose tap opens [confirmationIntent]. */
    fun show(confirmationIntent: Intent)

    /** Removes the confirmation notification, if any. */
    fun cancel()
}
