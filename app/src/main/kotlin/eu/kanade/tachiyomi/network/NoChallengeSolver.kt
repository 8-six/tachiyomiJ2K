package eu.kanade.tachiyomi.network

import okhttp3.Cookie
import okhttp3.Request

/** Gives up on every challenge until the WebView solver exists (`feature/webview`). */
object NoChallengeSolver : ChallengeSolver {
    override fun solve(
        request: Request,
        oldClearance: Cookie?,
    ): Boolean = false
}
