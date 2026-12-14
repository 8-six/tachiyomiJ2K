package eu.kanade.tachiyomi.novel.plugins

import okhttp3.HttpUrl
import java.net.InetAddress
import java.util.Locale

/** Decides which hosts and resolved addresses a plugin request may reach. */
interface NovelNetworkPolicy {
    fun allows(url: HttpUrl): Boolean

    fun allows(address: InetAddress): Boolean

    companion object {
        /** Blocks loopback, private, link-local, metadata and other non-public addresses (SSRF protection). */
        val PublicOnly: NovelNetworkPolicy =
            object : NovelNetworkPolicy {
                override fun allows(url: HttpUrl): Boolean {
                    val host = url.host.lowercase(Locale.ROOT).trimEnd('.')

                    if (host.isEmpty() || isBlockedHostName(host)) return false
                    val literal = parseLiteral(host)

                    return literal?.let(::isPublicAddress) ?: ('.' in host)
                }

                override fun allows(address: InetAddress): Boolean = isPublicAddress(address)
            }

        /** For local tests and loopback-only hosts; http(s) URLs without credentials are still required. */
        val AllowAll: NovelNetworkPolicy =
            object : NovelNetworkPolicy {
                override fun allows(url: HttpUrl): Boolean = true

                override fun allows(address: InetAddress): Boolean = true
            }
    }
}

private val BLOCKED_EXACT_HOSTS = setOf("localhost")
private val BLOCKED_HOST_SUFFIXES = setOf(".localhost", ".local", ".internal", ".home.arpa")

private fun isBlockedHostName(host: String): Boolean =
    host in BLOCKED_EXACT_HOSTS || BLOCKED_HOST_SUFFIXES.any(host::endsWith)

internal fun parseLiteral(host: String): InetAddress? =
    if (':' in host) parseIpv6Literal(host) else parseIpv4Literal(host)
