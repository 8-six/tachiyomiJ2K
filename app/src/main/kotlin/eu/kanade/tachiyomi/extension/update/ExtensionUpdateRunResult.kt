package eu.kanade.tachiyomi.extension.update

enum class ExtensionUpdateRunResult {
    Done,

    /** Every repository failed, so the check learned nothing. */
    Retry,
}
