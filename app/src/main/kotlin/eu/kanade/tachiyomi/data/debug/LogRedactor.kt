package eu.kanade.tachiyomi.data.debug

/**
 * Masks what a shared log must never carry: credentials in headers, tokens and passwords in URLs, JSON and form
 * bodies, and the user part of a URL. Sources and trackers may log a request; the log leaves the device.
 */
internal object LogRedactor {
    private const val MASK = "<redacted>"

    private val headerNames =
        listOf("authorization", "proxy-authorization", "cookie", "set-cookie", "x-api-key", "x-auth-token")
            .joinToString("|")
    private val secretKeys =
        listOf(
            "access_token",
            "refresh_token",
            "id_token",
            "token",
            "api_key",
            "apikey",
            "client_secret",
            "secret",
            "password",
            "passwd",
            "pass",
            "code",
            "session_?id",
            "sid",
            "auth",
        ).joinToString("|")

    private val headers = Regex("""(?i)\b($headerNames)(\s*[:=]\s*)\S.*""")
    private val bearer = Regex("""(?i)\b(bearer|basic)\s+[A-Za-z0-9._~+/=-]{6,}""")
    private val parameters = Regex("""(?i)\b($secretKeys)=[^&\s"',;]+""")
    private val json = Regex("""(?i)"($secretKeys)"(\s*:\s*)"[^"]*"""")
    private val userInfo = Regex("""(?i)\b([a-z][a-z0-9+.-]*://)[^/\s@]+@""")

    fun redact(line: String): String =
        line
            .replace(headers) { match -> "${match.groupValues[1]}${match.groupValues[2]}$MASK" }
            .replace(bearer) { match -> "${match.groupValues[1]} $MASK" }
            .replace(parameters) { match -> "${match.groupValues[1]}=$MASK" }
            .replace(json) { match -> """"${match.groupValues[1]}"${match.groupValues[2]}"$MASK"""" }
            .replace(userInfo) { match -> "${match.groupValues[1]}$MASK@" }
}
