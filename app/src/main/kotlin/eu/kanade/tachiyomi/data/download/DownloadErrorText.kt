package eu.kanade.tachiyomi.data.download

import android.content.Context
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.download.DownloadFailures

/** What went wrong with a download in the user's language; a source's own message stays as it came. */
internal fun Context.downloadErrorText(error: String): String =
    when (error) {
        DownloadFailures.NO_PAGES -> getString(R.string.download_error_no_pages)
        DownloadFailures.NO_SPACE -> getString(R.string.download_error_no_space)
        DownloadFailures.NO_FOLDER -> getString(R.string.download_error_no_folder)
        else -> error
    }
