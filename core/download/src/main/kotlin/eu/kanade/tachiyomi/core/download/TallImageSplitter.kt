package eu.kanade.tachiyomi.core.download

fun interface TallImageSplitter {
    /**
     * Splits the tall manga image at [path] into `<base>__001.jpg` parts and removes the original when every part is
     * written. Returns false and keeps the original when the split fails.
     */
    fun split(path: DownloadPath): Boolean
}
