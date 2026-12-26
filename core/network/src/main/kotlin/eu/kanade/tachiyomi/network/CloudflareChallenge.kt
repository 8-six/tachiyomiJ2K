package eu.kanade.tachiyomi.network

import okhttp3.Response

const val CLOUDFLARE_COOKIE_NAME = "cf_clearance"

private val CLOUDFLARE_ERROR_CODES = setOf(403, 503)
private val CLOUDFLARE_SERVERS = setOf("cloudflare-nginx", "cloudflare")

// Cloudflare marks a managed challenge with this header; J2K only read Server, which some proxies rewrite.
private const val CF_MITIGATED_HEADER = "cf-mitigated"

// A challenge page's markers. An origin's own 403 behind Cloudflare (for example a "Bot Verification" page)
// also has `Server: cloudflare` and Cloudflare's beacon scripts, but none of these markers.
private val CHALLENGE_MARKERS =
    listOf(
        "<title>just a moment",
        "attention required! | cloudflare",
        "id=\"challenge-form\"",
        "id='challenge-form'",
        "cf-challenge-running",
        "cf-browser-verification",
        "_cf_chl_opt",
    )
private const val PREVIEW_BYTES = 32L * 1024

internal fun isCloudflareChallenge(response: Response): Boolean =
    when {
        response.code !in CLOUDFLARE_ERROR_CODES -> false
        response.header(CF_MITIGATED_HEADER).equals("challenge", ignoreCase = true) -> true
        else -> response.header("Server") in CLOUDFLARE_SERVERS && isChallengePage(response)
    }

private fun isChallengePage(response: Response): Boolean {
    val body = runCatching { response.peekBody(PREVIEW_BYTES).string() }.getOrNull()

    // A cloudflare 403/503 with no readable body keeps J2K's behavior and goes to the solver.
    if (body.isNullOrBlank()) return true

    val page = body.lowercase()

    return CHALLENGE_MARKERS.any { marker -> marker in page }
}
