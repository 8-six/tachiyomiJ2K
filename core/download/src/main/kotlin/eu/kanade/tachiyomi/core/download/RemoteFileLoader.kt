package eu.kanade.tachiyomi.core.download

import java.io.IOException

fun interface RemoteFileLoader {
    @Throws(IOException::class)
    fun load(url: String): ByteArray
}
