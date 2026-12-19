package eu.kanade.tachiyomi.core.track.oauth

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/**
 * One login attempt: the [state] that the redirect must send back and the PKCE [codeVerifier] with
 * its [codeChallenge]. Keep it until the redirect arrives, and start a new one for every attempt.
 */
class OAuthRequest(
    val state: String,
    val codeVerifier: String,
) {
    /** The S256 challenge of [codeVerifier]. */
    val codeChallenge: String
        get() = encoder.encodeToString(MessageDigest.getInstance("SHA-256").digest(codeVerifier.toByteArray()))

    /** Neither value is printed. */
    override fun toString(): String = "OAuthRequest"

    companion object {
        private const val STATE_BYTES = 32
        private const val VERIFIER_BYTES = 64

        private val encoder = Base64.getUrlEncoder().withoutPadding()
        private val random = SecureRandom()

        fun create(): OAuthRequest =
            OAuthRequest(state = randomToken(STATE_BYTES), codeVerifier = randomToken(VERIFIER_BYTES))

        private fun randomToken(size: Int): String {
            val bytes = ByteArray(size)

            random.nextBytes(bytes)

            return encoder.encodeToString(bytes)
        }
    }
}
