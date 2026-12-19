package eu.kanade.tachiyomi.feature.browse.state

internal class FakeLocalFolderAccess : LocalFolderAccess {
    val granted = mutableSetOf<String>()
    val released = mutableListOf<String>()
    var isRefusing = false

    override fun grantedTrees(): Set<String> = granted.toSet()

    override fun keep(uri: String): Boolean {
        if (!isRefusing) granted += uri

        return !isRefusing
    }

    override fun release(uri: String) {
        granted -= uri
        released += uri
    }

    override fun documentId(uri: String): String? =
        uri
            .substringAfter("/tree/", missingDelimiterValue = "")
            .replace(oldValue = "%3A", newValue = ":")
            .ifEmpty { null }
}
