package eu.kanade.tachiyomi.extension

import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

/** The J2K values: a periodic job every 12 hours with 1 hour of flex, on any connection. */
data class ExtensionUpdateCheckSchedule(
    val minInterval: Duration = 12.hours,
    val flex: Duration = 1.hours,
    val network: ExtensionUpdateCheckNetwork = ExtensionUpdateCheckNetwork.Connected,
)

/** A clock that moved back counts as due, or a wrong date would stop the checks until it catches up. */
fun ExtensionUpdateCheckSchedule.isDue(
    lastRunMillis: Long?,
    nowMillis: Long,
): Boolean =
    lastRunMillis == null ||
        nowMillis < lastRunMillis ||
        nowMillis - lastRunMillis >= minInterval.inWholeMilliseconds
