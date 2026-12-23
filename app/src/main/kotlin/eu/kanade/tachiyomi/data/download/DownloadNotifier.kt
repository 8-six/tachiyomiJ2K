package eu.kanade.tachiyomi.data.download

import eu.kanade.tachiyomi.core.download.DownloadQueueState

interface DownloadNotifier {
    fun showProgress(state: DownloadQueueState)

    fun onFinished(state: DownloadQueueState)

    fun dismissProgress()

    /** J2K's notification of a queue the user paused, with Resume and Cancel all. */
    fun showPaused()

    fun dismissPaused()

    /** J2K's warning that a large bulk download may slow or block a source. */
    fun warnMassDownload()
}
