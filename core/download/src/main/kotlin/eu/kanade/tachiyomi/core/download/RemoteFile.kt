package eu.kanade.tachiyomi.core.download

data class RemoteFile(
    val url: String,
    val fileName: String,
) {
    init {
        require(url.isNotBlank()) { "remote url must not be blank" }
        require(isValidFileName(fileName)) { "invalid remote file name: '$fileName'" }
    }

    companion object {
        private const val MAX_NAME_LENGTH = 240
        private const val TMP_SUFFIX = ".tmp"

        private fun isValidFileName(name: String): Boolean =
            name.isNotEmpty() &&
                name.length <= MAX_NAME_LENGTH &&
                name != "." &&
                name != ".." &&
                !name.endsWith(TMP_SUFFIX) &&
                name.none { character ->
                    character == '/' || character == '\\' || character == '\u0000'
                }
    }
}
