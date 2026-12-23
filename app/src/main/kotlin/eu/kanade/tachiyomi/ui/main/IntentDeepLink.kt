package eu.kanade.tachiyomi.ui.main

import android.app.SearchManager
import android.content.Context
import android.content.Intent

/** Reads the extras that [requestFor] looks at; the search query has a different key for each action. */
fun Intent.toDeepLinkIntent(): DeepLinkIntent {
    val query =
        when (action) {
            Intent.ACTION_SEND -> getStringExtra(Intent.EXTRA_TEXT)
            SHORTCUT_SOURCE -> getStringExtra(EXTRA_SOURCE_QUERY)
            INTENT_SEARCH -> getStringExtra(INTENT_SEARCH_QUERY) ?: getStringExtra(EXTRA_SOURCE_QUERY)
            Intent.ACTION_VIEW -> cubariLink()
            else -> getStringExtra(SearchManager.QUERY)
        }

    return DeepLinkIntent(
        action = action,
        query = query,
        sourceId = if (hasExtra(EXTRA_SOURCE_ID)) getLongExtra(EXTRA_SOURCE_ID, 0L) else null,
        sourceName = getStringExtra(EXTRA_SOURCE_NAME),
        extensionFilter = getStringExtra(INTENT_SEARCH_FILTER),
        entryPath = getStringExtra(EXTRA_ENTRY_PATH),
        chapterPath = getStringExtra(EXTRA_CHAPTER_PATH),
        repoUrl = repoUrl(),
        isUpdateAllExtensions = getBooleanExtra(EXTRA_UPDATE_ALL_EXTENSIONS, false),
    )
}

/** The intent of a launcher shortcut that [toDeepLinkIntent] reads back as this link. */
fun DeepLinkIntent.toShortcutIntent(context: Context): Intent {
    val intent = Intent(context, MainActivity::class.java).setAction(action)

    sourceId?.let { id -> intent.putExtra(EXTRA_SOURCE_ID, id) }
    sourceName?.let { name -> intent.putExtra(EXTRA_SOURCE_NAME, name) }
    entryPath?.let { path -> intent.putExtra(EXTRA_ENTRY_PATH, path) }

    return intent
}

// J2K reads cubari.moe chapter links itself; here the link goes to the extension that knows the site.
private fun Intent.cubariLink(): String? =
    data?.takeIf { uri -> uri.scheme == "https" && uri.host == "cubari.moe" }?.toString()

// J2K reads mihon://extension-store?url=… and the older tachiyomi://add-repo?url=… that repository sites still use.
private fun Intent.repoUrl(): String? {
    val link =
        data?.takeIf { uri ->
            when (uri.scheme) {
                "mihon" -> uri.host == "extension-store"
                "tachiyomi" -> uri.host == "add-repo"
                else -> false
            }
        }

    return link?.getQueryParameter("url")?.takeIf(String::isNotBlank)
}
