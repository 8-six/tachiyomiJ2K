package eu.kanade.tachiyomi.extension

/**
 * An extension APK as the loader sees it.
 *
 * [signers] are the SHA-256 digests (lower case hex) of the certificates that decide trust: every signer of a
 * multi-signer APK, or the current certificate of a single-signer APK. [signerHistory] adds the older certificates
 * of a rotated key and is used only to check that an update comes from the same publisher.
 */
data class ExtensionPackage(
    val pkgName: String,
    val name: String,
    val versionName: String?,
    val versionCode: Long,
    val sourceDir: String,
    val signers: List<String>,
    val signerHistory: List<String>,
    val metadata: ExtensionMetadata,
    val isShared: Boolean,
)
