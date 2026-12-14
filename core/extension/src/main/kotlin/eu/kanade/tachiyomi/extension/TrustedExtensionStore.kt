package eu.kanade.tachiyomi.extension

/** Persists the extensions the user trusted. The host decides where. */
interface TrustedExtensionStore {
    /**
     * True only when [pkgName] at [versionCode] was trusted and every one of [signers] was part of that decision.
     * An unknown signer makes it false, so a package that gained a signer is not trusted by an older entry.
     */
    fun isTrusted(
        pkgName: String,
        versionCode: Long,
        signers: List<String>,
    ): Boolean

    /** Replaces the entries of [pkgName] for older versions. */
    fun trust(
        pkgName: String,
        versionCode: Long,
        signers: List<String>,
    )

    fun revokeAll()
}
