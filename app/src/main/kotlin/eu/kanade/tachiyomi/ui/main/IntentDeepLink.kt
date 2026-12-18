package eu.kanade.tachiyomi.ui.main

import android.app.SearchManager
import android.content.Intent

/** Reads the extras that [requestFor] looks at; the search query has a different key for each action. */
fun Intent.toDeepLinkIntent(): DeepLinkIntent {
    val query =
        when (action) {
            Intent.ACTION_SEND -> getStringExtra(Intent.EXTRA_TEXT)
            SHORTCUT_SOURCE -> getStringExtra(EXTRA_SOURCE_QUERY)
            INTENT_SEARCH -> getStringExtra(INTENT_SEARCH_QUERY)
            else -> getStringExtra(SearchManager.QUERY)
        }

    return DeepLinkIntent(
        action = action,
        query = query,
        sourceId = if (hasExtra(EXTRA_SOURCE_ID)) getLongExtra(EXTRA_SOURCE_ID, 0L) else null,
        sourceName = getStringExtra(EXTRA_SOURCE_NAME),
        entryPath = getStringExtra(EXTRA_ENTRY_PATH),
    )
}
