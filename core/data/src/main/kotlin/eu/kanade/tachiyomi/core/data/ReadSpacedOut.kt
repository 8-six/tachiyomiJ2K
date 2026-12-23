package eu.kanade.tachiyomi.core.data

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.transform

/**
 * [read] after each signal, then nothing for [gapMillis]: the first write is read at once, and those that follow within
 * the gap, as a library update makes them, are read together after it. The upstream must be conflated.
 */
internal fun <T> Flow<Any?>.readSpacedOut(
    gapMillis: Long,
    read: () -> T,
): Flow<T> =
    transform {
        emit(read())
        delay(gapMillis)
    }
