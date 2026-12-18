package eu.kanade.tachiyomi.core.data

/** Hears each work a restore has gone through, restored or skipped, as J2K's "title (X/N)" restore progress. */
fun interface RestoreProgressListener {
    fun onWork(
        done: Int,
        total: Int,
        title: String,
    )
}
