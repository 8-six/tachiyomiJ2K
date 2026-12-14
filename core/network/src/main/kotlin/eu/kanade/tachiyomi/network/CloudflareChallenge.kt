package eu.kanade.tachiyomi.network

import okhttp3.Response

internal const val CLOUDFLARE_COOKIE_NAME = "cf_clearance"

private val CLOUDFLARE_ERROR_CODES = setOf(403, 503)
private val CLOUDFLARE_SERVERS = setOf("cloudflare-nginx", "cloudflare")

internal fun isCloudflareChallenge(response: Response): Boolean =
    response.code in CLOUDFLARE_ERROR_CODES && response.header("Server") in CLOUDFLARE_SERVERS
