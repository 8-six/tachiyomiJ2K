package eu.kanade.tachiyomi.domain.browse.local

enum class LocalFolderStatus {
    OK,

    /** The tree is stored but its persisted permission is gone, e.g. after the app was restored or the card removed. */
    ACCESS_LOST,
}
