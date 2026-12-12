package eu.kanade.tachiyomi.ui.more

import android.app.Activity
import android.widget.LinearLayout
import android.widget.TextView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.google.android.material.progressindicator.LinearProgressIndicator
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.updater.AppDownloadInstallJob
import eu.kanade.tachiyomi.util.system.dpToPx
import eu.kanade.tachiyomi.util.system.getResourceColor
import eu.kanade.tachiyomi.util.system.materialAlertDialog
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// 8SIX -->

/**
 * Shows the update download in the app, not only in the notification. It closes once the
 * download ends; the installer, or the notification on errors, takes over from there. Hiding
 * it doesn't stop the download.
 */
object UpdateProgressDialog {
    fun show(activity: Activity) {
        val owner = activity as? LifecycleOwner ?: return
        val progressBar =
            LinearProgressIndicator(activity).apply {
                isIndeterminate = true
                max = 100
            }
        val percent =
            TextView(activity).apply {
                setTextColor(activity.getResourceColor(android.R.attr.textColorSecondary))
                setPadding(0, 8.dpToPx, 0, 0)
            }
        val content =
            LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(24.dpToPx, 16.dpToPx, 24.dpToPx, 0)
                addView(progressBar)
                addView(percent)
            }
        val dialog =
            activity
                .materialAlertDialog()
                .setTitle(R.string.downloading_update)
                .setView(content)
                .setPositiveButton(R.string.hide, null)
                .create()
        val job =
            owner.lifecycleScope.launch {
                // The job may not have started yet: wait for it, then follow it until it ends
                AppDownloadInstallJob.downloadProgress.first { it != null }
                AppDownloadInstallJob.downloadProgress.collect { progress ->
                    if (progress == null) {
                        dialog.dismiss()
                        return@collect
                    }
                    if (progress > 0) {
                        if (progressBar.isIndeterminate) progressBar.isIndeterminate = false
                        progressBar.setProgressCompat(progress, true)
                    }
                    percent.text = activity.getString(R.string.percent_value, progress)
                }
            }
        // Closed with the activity, so a recreated activity doesn't leak its window
        val closeWithActivity =
            LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_DESTROY) dialog.dismiss() }
        owner.lifecycle.addObserver(closeWithActivity)
        dialog.setOnDismissListener {
            job.cancel()
            owner.lifecycle.removeObserver(closeWithActivity)
        }
        dialog.show()
    }
}
// 8SIX <--
