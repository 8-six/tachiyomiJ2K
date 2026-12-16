package eu.kanade.tachiyomi.feature.reader.shared

/** Reports whether the device currently has a network path with internet capability. */
fun interface ReaderNetworkStatus {
    fun isAvailable(): Boolean
}
