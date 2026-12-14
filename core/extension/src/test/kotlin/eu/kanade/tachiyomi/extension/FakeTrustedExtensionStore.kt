package eu.kanade.tachiyomi.extension

class FakeTrustedExtensionStore : TrustedExtensionStore {
    private val entries = mutableMapOf<String, Pair<Long, Set<String>>>()

    override fun isTrusted(
        pkgName: String,
        versionCode: Long,
        signers: List<String>,
    ): Boolean {
        val entry = entries[pkgName]

        return entry != null && entry.first == versionCode && entry.second.containsAll(signers)
    }

    override fun trust(
        pkgName: String,
        versionCode: Long,
        signers: List<String>,
    ) {
        entries[pkgName] = versionCode to signers.toSet()
    }

    override fun revokeAll() {
        entries.clear()
    }
}
