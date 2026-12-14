package eu.kanade.tachiyomi.data.extension

import android.content.SharedPreferences
import androidx.core.content.edit
import eu.kanade.tachiyomi.extension.TrustedExtensionStore

/**
 * Keeps one string per trust decision in [preferences]: `package:versionCode:signer,signer`. Package names and signer
 * digests hold no `:` or `, `, so the format is unambiguous. An entry that does not parse is ignored and dropped by
 * the next write.
 */
class PreferencesTrustedExtensionStore(
    private val preferences: SharedPreferences,
) : TrustedExtensionStore {
    private val lock = Any()

    override fun isTrusted(
        pkgName: String,
        versionCode: Long,
        signers: List<String>,
    ): Boolean =
        synchronized(lock) {
            signers.isNotEmpty() &&
                entries().any {
                    it.pkgName == pkgName && it.versionCode == versionCode && it.signers.containsAll(signers)
                }
        }

    override fun trust(
        pkgName: String,
        versionCode: Long,
        signers: List<String>,
    ) {
        synchronized(lock) {
            val kept = entries().filterNot { it.pkgName == pkgName && it.versionCode < versionCode }
            val added = TrustEntry(pkgName, versionCode, signers.toSet())

            preferences.edit { putStringSet(ENTRIES_KEY, (kept + added).mapTo(mutableSetOf()) { it.encoded }) }
        }
    }

    override fun revokeAll() {
        synchronized(lock) {
            preferences.edit { remove(ENTRIES_KEY) }
        }
    }

    private fun entries(): List<TrustEntry> =
        preferences.getStringSet(ENTRIES_KEY, null).orEmpty().mapNotNull { TrustEntry.parse(it) }

    private data class TrustEntry(
        val pkgName: String,
        val versionCode: Long,
        val signers: Set<String>,
    ) {
        val encoded: String
            get() = "$pkgName$SEPARATOR$versionCode$SEPARATOR${signers.sorted().joinToString(SIGNER_SEPARATOR)}"

        companion object {
            fun parse(value: String): TrustEntry? {
                val parts = value.split(SEPARATOR)
                val versionCode = parts.getOrNull(VERSION_INDEX)?.toLongOrNull()

                return if (parts.size == PART_COUNT && versionCode != null) {
                    TrustEntry(parts[PACKAGE_INDEX], versionCode, parts[SIGNERS_INDEX].split(SIGNER_SEPARATOR).toSet())
                } else {
                    null
                }
            }
        }
    }

    companion object {
        const val PREFERENCES_NAME = "trusted_extensions"

        private const val ENTRIES_KEY = "entries"
        private const val SEPARATOR = ":"
        private const val SIGNER_SEPARATOR = ","
        private const val PART_COUNT = 3
        private const val PACKAGE_INDEX = 0
        private const val VERSION_INDEX = 1
        private const val SIGNERS_INDEX = 2
    }
}
