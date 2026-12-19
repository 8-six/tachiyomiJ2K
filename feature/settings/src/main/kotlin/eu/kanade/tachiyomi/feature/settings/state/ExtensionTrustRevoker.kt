package eu.kanade.tachiyomi.feature.settings.state

/** Forgets every unknown extension the user trusted. The app answers it from its trusted extension store. */
fun interface ExtensionTrustRevoker {
    fun revokeAll()
}
