package eu.kanade.tachiyomi.extension

import android.os.Bundle

/** The manifest `meta-data` of an extension that the host reads. Keys are fixed by the extension ABI. */
data class ExtensionMetadata(
    val sourceClasses: String?,
    val factoryClass: String?,
    val isNsfw: Boolean,
    val displayName: String?,
    val hasContentWarning: Boolean,
    val declaredLibVersion: Float?,
    val migratorClass: String?,
) {
    companion object {
        const val SOURCE_CLASS = "tachiyomi.extension.class"
        const val SOURCE_FACTORY = "tachiyomi.extension.factory"
        const val NSFW = "tachiyomi.extension.nsfw"
        const val NAME = "tachiyomix.name"
        const val CONTENT_WARNING = "tachiyomix.contentWarning"
        const val EXTENSION_LIB = "tachiyomix.extensionLib"
        const val MIGRATOR_CLASS = "tachiyomix.migratorClass"

        private const val FLAG_SET = 1

        fun from(bundle: Bundle?): ExtensionMetadata {
            val declaredLib = bundle?.getFloat(EXTENSION_LIB, Float.NaN)

            return ExtensionMetadata(
                sourceClasses = bundle?.getString(SOURCE_CLASS),
                factoryClass = bundle?.getString(SOURCE_FACTORY),
                isNsfw = bundle?.getInt(NSFW) == FLAG_SET,
                displayName = bundle?.getString(NAME),
                hasContentWarning = bundle?.getInt(CONTENT_WARNING) == FLAG_SET,
                declaredLibVersion = declaredLib?.takeUnless { it.isNaN() },
                migratorClass = bundle?.getString(MIGRATOR_CLASS),
            )
        }
    }
}
