package eu.kanade.tachiyomi.data.library.update

enum class LibraryUpdateOutcome {
    DONE,

    /** An automatic run found another update running; WorkManager tries it again later, as J2K does. */
    BUSY,

    /** An automatic run limited to Wi-Fi found none. */
    NOT_ALLOWED,
}
