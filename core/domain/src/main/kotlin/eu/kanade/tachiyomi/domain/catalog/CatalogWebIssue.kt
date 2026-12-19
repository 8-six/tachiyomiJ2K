package eu.kanade.tachiyomi.domain.catalog

/** A failed page the user can fix in the source's WebView: pass a Cloudflare check or log in to the site. */
enum class CatalogWebIssue {
    CLOUDFLARE,
    LOGIN,
}
