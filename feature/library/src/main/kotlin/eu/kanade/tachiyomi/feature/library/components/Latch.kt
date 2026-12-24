package eu.kanade.tachiyomi.feature.library.components

/** Remembers that something happened once, without being state: what sets it recomposes anyway. */
internal class Latch {
    var isSet = false
        private set

    fun set(isNow: Boolean): Boolean {
        if (isNow) isSet = true

        return isSet
    }
}
