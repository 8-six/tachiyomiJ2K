package eu.kanade.tachiyomi.network

import android.webkit.WebView
import org.robolectric.annotation.Implements

/** Leaves the framework's own WebView, which throws on a phone with no WebView package, in Robolectric's place. */
@Implements(WebView::class)
class MissingWebView
