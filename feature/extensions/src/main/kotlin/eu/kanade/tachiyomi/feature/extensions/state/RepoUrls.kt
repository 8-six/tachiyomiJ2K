package eu.kanade.tachiyomi.feature.extensions.state

/**
 * J2K's offline check before the network one: an https URL with no spaces. No file name is required, since an index
 * can be served from anywhere.
 */
internal object RepoUrls {
    private val pattern = Regex("""^https://\S+$""")

    fun isValid(url: String): Boolean = url.matches(pattern)
}
