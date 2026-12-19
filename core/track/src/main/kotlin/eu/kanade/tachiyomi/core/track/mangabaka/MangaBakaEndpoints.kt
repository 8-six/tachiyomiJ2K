package eu.kanade.tachiyomi.core.track.mangabaka

/** Where MangaBaka's API and OAuth server answer. The defaults are J2K's; tests point them at a local server. */
data class MangaBakaEndpoints(
    val apiUrl: String = "https://api.mangabaka.org",
    val oauthUrl: String = "https://mangabaka.org/auth/oauth2",
)
