package eu.kanade.tachiyomi.core.track.oauth

/**
 * The client credentials an OAuth tracker needs. The app passes them in from its build secrets, so
 * no client secret is in the source.
 */
class OAuthClient(
    val clientId: String,
    val clientSecret: String,
) {
    val isConfigured: Boolean
        get() = clientId.isNotBlank() && clientSecret.isNotBlank()

    /** The secret is never printed. */
    override fun toString(): String = "OAuthClient(clientId=$clientId)"
}
