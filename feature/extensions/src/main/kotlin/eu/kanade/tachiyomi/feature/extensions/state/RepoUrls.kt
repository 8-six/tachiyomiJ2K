package eu.kanade.tachiyomi.feature.extensions.state

/**
 * J2K's offline check before the network one: an https URL with no spaces. No file name is required, since an index
 * can be served from anywhere.
 */
internal object RepoUrls {
    private val pattern = Regex("""^https://\S+$""")

    private val github = Regex("""^https://(?:raw\.githubusercontent|github)\.com/([^/]+/[^/]+)/.+$""")

    /** The owner and repository of an index on GitHub, or [url] without its scheme, for a store with no name. */
    fun shorten(url: String): String = url.replace(regex = github, replacement = "$1").substringAfter("://")

    fun isValid(url: String): Boolean = url.matches(pattern)
}
