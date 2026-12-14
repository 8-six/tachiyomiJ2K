package eu.kanade.tachiyomi.novel.plugins

import java.net.InetAddress

private const val IPV4_BYTES = 4
private const val IPV6_BYTES = 16
private const val BYTE_MASK = 0xff
private const val IPV4_LOW = 0
private const val IPV4_FIRST_RESERVED = 240
private const val IPV4_FIRST_SHARED = 100
private const val IPV4_FIRST_BENCHMARK = 198
private const val IPV4_FIRST_192 = 192
private const val IPV4_FIRST_203 = 203
private const val IPV4_SECOND_BENCHMARK_LOW = 18
private const val IPV4_SECOND_BENCHMARK_HIGH = 19
private const val IPV4_SECOND_DOC_198 = 51
private const val IPV4_THIRD_DOC_198 = 100
private const val IPV4_THIRD_DOC_203 = 113
private const val IPV4_CGNAT_LOW = 64
private const val IPV4_CGNAT_HIGH = 127

private val IPV4_DOC_192_THIRD = setOf(0, 2)

internal fun isPublicAddress(address: InetAddress): Boolean {
    val isLocal = address.isAnyLocalAddress || address.isLoopbackAddress || address.isLinkLocalAddress
    val isPrivateOrMulticast = address.isSiteLocalAddress || address.isMulticastAddress

    if (isLocal || isPrivateOrMulticast) return false
    val bytes = address.address

    return when (bytes.size) {
        IPV4_BYTES -> isPublicIpv4(bytes)
        IPV6_BYTES -> isPublicIpv6(bytes)
        else -> false
    }
}

internal fun isPublicIpv4(bytes: ByteArray): Boolean {
    val first = bytes[0].toInt() and BYTE_MASK
    val second = bytes[1].toInt() and BYTE_MASK
    val third = bytes[2].toInt() and BYTE_MASK

    return !isBlockedIpv4Leading(first) &&
        !isBlockedIpv4Range(first, second) &&
        !isIpv4Documentation(first, second, third)
}

private fun isBlockedIpv4Leading(first: Int): Boolean = first == IPV4_LOW || first >= IPV4_FIRST_RESERVED

private fun isBlockedIpv4Range(
    first: Int,
    second: Int,
): Boolean = isIpv4Cgnat(first, second) || isIpv4Benchmark(first, second)

private fun isIpv4Cgnat(
    first: Int,
    second: Int,
): Boolean = first == IPV4_FIRST_SHARED && second in IPV4_CGNAT_LOW..IPV4_CGNAT_HIGH

private fun isIpv4Benchmark(
    first: Int,
    second: Int,
): Boolean = first == IPV4_FIRST_BENCHMARK && second in IPV4_SECOND_BENCHMARK_LOW..IPV4_SECOND_BENCHMARK_HIGH

private fun isIpv4Documentation(
    first: Int,
    second: Int,
    third: Int,
): Boolean =
    when {
        first == IPV4_FIRST_192 && second == 0 && third in IPV4_DOC_192_THIRD -> true
        first == IPV4_FIRST_BENCHMARK && second == IPV4_SECOND_DOC_198 && third == IPV4_THIRD_DOC_198 -> true
        first == IPV4_FIRST_203 && second == 0 && third == IPV4_THIRD_DOC_203 -> true
        else -> false
    }
