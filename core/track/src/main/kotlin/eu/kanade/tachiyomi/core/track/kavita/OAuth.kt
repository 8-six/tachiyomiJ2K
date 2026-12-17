package eu.kanade.tachiyomi.core.track.kavita

/** The JWTs of the configured Kavita source instances, as J2K's `OAuth`; only instances that got a token are kept. */
class OAuth(
    val authentications: List<SourceAuth> = emptyList(),
) {
    /** The JWT of the instance whose API address is [apiUrl], or null when none is. */
    fun getToken(apiUrl: String): String? = authentications.firstOrNull { it.apiUrl == apiUrl }?.jwtToken

    override fun toString(): String = "OAuth(authentications=$authentications)"
}
