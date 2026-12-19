package eu.kanade.tachiyomi.network

import okhttp3.Response

const val CLOUDFLARE_COOKIE_NAME = "cf_clearance"

private val CLOUDFLARE_ERROR_CODES = setOf(403, 503)
private val CLOUDFLARE_SERVERS = setOf("cloudflare-nginx", "cloudflare")

// Cloudflare marks a managed challenge with this header; J2K only read Server, which some proxies rewrite.
private const val CF_MITIGATED_HEADER = "cf-mitigated"

internal fun isCloudflareChallenge(response: Response): Boolean =
    response.code in CLOUDFLARE_ERROR_CODES &&
        (
            response.header("Server") in CLOUDFLARE_SERVERS ||
                response.header(CF_MITIGATED_HEADER).equals("challenge", ignoreCase = true)
        )
