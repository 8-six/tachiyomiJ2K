package eu.kanade.tachiyomi.extension

/** Why a Shizuku install went to the package installer instead. */
enum class ShizukuFallback {
    NOT_INSTALLED,
    NOT_RUNNING,
    PERMISSION_DENIED,
}
