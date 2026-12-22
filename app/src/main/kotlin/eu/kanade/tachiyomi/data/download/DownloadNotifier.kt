package eu.kanade.tachiyomi.data.download

import eu.kanade.tachiyomi.core.download.DownloadQueueState

interface DownloadNotifier {
    fun showProgress(state: DownloadQueueState)

    fun onFinished(state: DownloadQueueState)

    fun dismissProgress()

    /** J2K's warning that a large bulk download may slow or block a source. */
    fun warnMassDownload()
}
