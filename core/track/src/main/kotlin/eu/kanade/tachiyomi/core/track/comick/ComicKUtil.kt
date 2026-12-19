package eu.kanade.tachiyomi.core.track.comick

import java.util.Base64

private const val HID_LENGTH = 8
private const val HID_BYTES = 6
private const val HID_BITS = 48
private const val BITS_PER_BYTE = 8
private const val BYTE_MASK = 0xFFL

private const val API_READING = 1
private const val API_COMPLETED = 2
private const val API_ON_HOLD = 3
private const val API_DROPPED = 4
private const val API_PLAN_TO_READ = 5

/**
 * The tracker id of a ComicK HID. A HID is the base64url of a 48 bit number; that number is the id, which loses
 * nothing and can't collide, as ComicK's guidance for trackers asks.
 */
internal fun String.asHidToLong(): Long {
    require(length == HID_LENGTH) { "A HID has $HID_LENGTH characters, got $length" }

    return Base64
        .getUrlDecoder()
        .decode(this)
        .fold(0L) { acc, byte -> acc shl BITS_PER_BYTE or (byte.toLong() and BYTE_MASK) }
}

// The characters of base64url; eight of them are always a HID.
private val hidPattern = Regex("[A-Za-z0-9_-]{$HID_LENGTH}")

/** Whether this is a HID, so [asHidToLong] can read it. */
internal fun String.isHid(): Boolean = hidPattern.matches(this)

/** The HID of a tracker id made by [asHidToLong]. */
internal fun Long.toHid(): String {
    require(this in 0 until (1L shl HID_BITS)) { "Not in the 48 bit range of a HID: $this" }

    val bytes = ByteArray(HID_BYTES) { (this shr BITS_PER_BYTE * (HID_BYTES - 1 - it)).toByte() }

    return Base64.getUrlEncoder().encodeToString(bytes)
}

/** The HID of a tracker id made by [asHidToLong], or null for an id that no HID stands for. */
internal fun Long.toHidOrNull(): String? = if (this in 0 until (1L shl HID_BITS)) toHid() else null

/** The follow status ComicK's API takes: 1 reading, 2 completed, 3 on hold, 4 dropped, 5 plan to read. */
internal fun Int.toApiListStatus(): Int =
    when (this) {
        ComicK.READING -> API_READING
        ComicK.COMPLETED -> API_COMPLETED
        ComicK.ON_HOLD -> API_ON_HOLD
        ComicK.DROPPED -> API_DROPPED
        ComicK.PLAN_TO_READ -> API_PLAN_TO_READ
        else -> throw IllegalArgumentException("Unknown status: $this")
    }

/** The status of a follow status of ComicK's API. One added later counts as reading, so the library still reads. */
internal fun Int.fromApiListStatus(): Int =
    when (this) {
        API_READING -> ComicK.READING
        API_COMPLETED -> ComicK.COMPLETED
        API_ON_HOLD -> ComicK.ON_HOLD
        API_DROPPED -> ComicK.DROPPED
        API_PLAN_TO_READ -> ComicK.PLAN_TO_READ
        else -> ComicK.READING
    }
