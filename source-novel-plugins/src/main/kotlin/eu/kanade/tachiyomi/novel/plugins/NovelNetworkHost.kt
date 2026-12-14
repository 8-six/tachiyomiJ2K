package eu.kanade.tachiyomi.novel.plugins

import java.net.InetAddress
import java.net.UnknownHostException

private const val IPV4_BYTES = 4
private const val IPV4_MAX_PART = 255
private const val IPV4_MAX_PART_CHARS = 3
private const val IPV6_LITERAL_CHARS = "0123456789abcdefABCDEF:.%"

internal fun parseIpv4Literal(host: String): InetAddress? {
    val values = host.split('.').takeIf { it.size == IPV4_BYTES }?.map(::parseIpv4Part)

    if (values == null || values.any { it == null }) return null
    val bytes = ByteArray(IPV4_BYTES) { index -> checkNotNull(values[index]).toByte() }

    return InetAddress.getByAddress(bytes)
}

private fun parseIpv4Part(part: String): Int? {
    if (part.isEmpty() || part.length > IPV4_MAX_PART_CHARS || !part.all(Char::isDigit)) return null
    return part.toIntOrNull()?.takeIf { it in 0..IPV4_MAX_PART }
}

internal fun parseIpv6Literal(host: String): InetAddress? {
    val candidate = host.removePrefix("[").removeSuffix("]")

    if (candidate.any { it !in IPV6_LITERAL_CHARS }) return null

    return try {
        InetAddress.getByName(candidate)
    } catch (_: UnknownHostException) {
        null
    }
}
