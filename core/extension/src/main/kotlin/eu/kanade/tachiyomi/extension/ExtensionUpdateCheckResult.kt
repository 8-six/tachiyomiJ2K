package eu.kanade.tachiyomi.extension

/**
 * [pending] holds every update that waits, for the badge count. [toNotify] is the part of it the user was not told
 * about yet. [notified] is the set to store: the keys of [pending], so the key of an installed or withdrawn update
 * is dropped.
 */
data class ExtensionUpdateCheckResult(
    val pending: List<AvailableExtension>,
    val toNotify: List<AvailableExtension>,
    val notified: Set<ExtensionUpdateCheckKey>,
)
