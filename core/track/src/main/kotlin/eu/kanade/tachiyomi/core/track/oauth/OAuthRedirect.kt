package eu.kanade.tachiyomi.core.track.oauth

import eu.kanade.tachiyomi.core.track.TrackerException
import java.net.URI
import java.net.URLDecoder
import java.security.MessageDigest

/** Checks an OAuth redirect against the request that started it and reads its parameters. */
object OAuthRedirect {
    /**
     * The query and fragment parameters of [redirect] for the tracker [syncId]. The redirect must go
     * to [redirectUri] exactly (scheme, host and path), carry the [request]'s state and no `error`;
     * otherwise it is [TrackerException.OAuthFailed]. With [stateOptional], for a tracker whose flow
     * may not echo the state, a redirect without one passes, but a different state still fails.
     */
    fun parse(
        syncId: Int,
        redirect: String,
        redirectUri: String,
        request: OAuthRequest,
        stateOptional: Boolean = false,
    ): Map<String, String> {
        val uri = target(syncId = syncId, redirect = redirect, redirectUri = redirectUri)
        val params = parameters(uri.rawQuery) + parameters(uri.rawFragment)
        val state = params["state"] ?: request.state.takeIf { stateOptional }.orEmpty()

        when {
            !MessageDigest.isEqual(state.toByteArray(), request.state.toByteArray()) -> {
                throw TrackerException.OAuthFailed(syncId, "state mismatch")
            }

            "error" in params -> {
                throw TrackerException.OAuthFailed(syncId, "refused (${params.getValue("error")})")
            }

            else -> {
                return params
            }
        }
    }

    private fun target(
        syncId: Int,
        redirect: String,
        redirectUri: String,
    ): URI {
        val uri = runCatching { URI(redirect) }.getOrNull()

        if (uri == null || !uri.sameTarget(URI(redirectUri))) {
            throw TrackerException.OAuthFailed(syncId, "unexpected redirect")
        }

        return uri
    }

    private fun URI.sameTarget(other: URI): Boolean =
        scheme.equals(other.scheme, ignoreCase = true) &&
            host.orEmpty().equals(other.host.orEmpty(), ignoreCase = true) &&
            path.orEmpty().trimEnd('/') == other.path.orEmpty().trimEnd('/')

    private fun parameters(raw: String?): Map<String, String> =
        raw
            .orEmpty()
            .split('&')
            .filter { it.isNotEmpty() }
            .associate { pair ->
                val key = pair.substringBefore('=')
                val value = pair.substringAfter('=', missingDelimiterValue = "")

                decode(key) to decode(value)
            }

    // The overload that takes a Charset came with Android 13.
    private fun decode(value: String): String = URLDecoder.decode(value, Charsets.UTF_8.name())
}
