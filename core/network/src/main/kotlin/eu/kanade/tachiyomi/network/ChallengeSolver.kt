package eu.kanade.tachiyomi.network

import okhttp3.Cookie
import okhttp3.Request

fun interface ChallengeSolver {
    /**
     * Blocks until a Cloudflare challenge for [request] is solved and a new cf_clearance cookie is stored for
     * its URL. Runs on an OkHttp thread, never the main thread. Returns false when the solver gives up.
     */
    fun solve(
        request: Request,
        oldClearance: Cookie?,
    ): Boolean
}
