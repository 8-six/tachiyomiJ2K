package eu.kanade.tachiyomi.core.track.kavita

/**
 * The JWT of the Kavita source instance [sourceId] (1 to 3), for the server at [apiUrl]. The token is never printed.
 */
data class SourceAuth(
    val sourceId: Int,
    val apiUrl: String,
    val jwtToken: String,
) {
    override fun toString(): String = "SourceAuth(sourceId=$sourceId, apiUrl=$apiUrl, jwtToken=<redacted>)"
}
