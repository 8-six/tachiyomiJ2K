package eu.kanade.tachiyomi.novel.plugins

private const val IPV6_BYTES = 16
private const val BYTE_MASK = 0xff
private const val IPV6_ULA_FLAG = 0xfe
private const val IPV6_ULA_PREFIX = 0xfc
private const val IPV6_SITE_LOCAL_FLAG = 0xc0
private const val IPV4_MAPPED_MARKER_FIRST = 10
private const val IPV4_MAPPED_MARKER_SECOND = 11
private const val IPV4_MAPPED_OFFSET = 12
private val NAT64_PREFIX = intArrayOf(0, 0x64, 0xff, 0x9b)

internal fun isPublicIpv6(bytes: ByteArray): Boolean {
    val first = bytes[0].toInt() and BYTE_MASK
    val second = bytes[1].toInt() and BYTE_MASK

    if (isIpv6UniqueLocal(first) || isIpv6SiteLocal(first, second)) return false

    return if (isIpv4Embedded(bytes)) {
        isPublicIpv4(bytes.copyOfRange(fromIndex = IPV4_MAPPED_OFFSET, toIndex = IPV6_BYTES))
    } else {
        true
    }
}

private fun isIpv6UniqueLocal(first: Int): Boolean = first and IPV6_ULA_FLAG == IPV6_ULA_PREFIX

private fun isIpv6SiteLocal(
    first: Int,
    second: Int,
): Boolean = first == IPV6_ULA_FLAG && second and IPV6_SITE_LOCAL_FLAG == IPV6_SITE_LOCAL_FLAG

private fun isIpv4Embedded(bytes: ByteArray): Boolean = isIpv4Mapped(bytes) || isIpv4Compatible(bytes) || isNat64(bytes)

private fun isIpv4Mapped(bytes: ByteArray): Boolean =
    bytes[IPV4_MAPPED_MARKER_FIRST].toInt() and BYTE_MASK == BYTE_MASK &&
        bytes[IPV4_MAPPED_MARKER_SECOND].toInt() and BYTE_MASK == BYTE_MASK &&
        allZero(bytes, fromIndex = 0, toIndex = IPV4_MAPPED_MARKER_FIRST)

private fun isIpv4Compatible(bytes: ByteArray): Boolean = allZero(bytes, fromIndex = 0, toIndex = IPV4_MAPPED_OFFSET)

private fun isNat64(bytes: ByteArray): Boolean =
    NAT64_PREFIX.indices.all { index ->
        bytes[index].toInt() and BYTE_MASK == NAT64_PREFIX[index]
    } && allZero(bytes, fromIndex = NAT64_PREFIX.size, toIndex = IPV4_MAPPED_OFFSET)

private fun allZero(
    bytes: ByteArray,
    fromIndex: Int,
    toIndex: Int,
): Boolean = (fromIndex..<toIndex).all { bytes[it].toInt() == 0 }
