package eu.kanade.tachiyomi.data.download

fun interface DownloadNetworkStatus {
    fun isAllowed(onlyOverWifi: Boolean): Boolean

    fun observe(onChanged: () -> Unit) {}
}
