package eu.kanade.tachiyomi.source.local

import com.github.junrar.exception.RarException
import java.io.IOException

/** A corrupt or unreadable file is an expected case: the caller skips the item instead of failing. */
internal inline fun <T> orNullOnBadFile(block: () -> T): T? =
    try {
        block()
    } catch (_: IOException) {
        null
    } catch (_: RarException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }
