package eu.kanade.tachiyomi.feature.extensions.state

/** J2K's install steps, shown on the row while an install or update runs and once it ends. */
enum class InstallStep {
    PENDING,
    DOWNLOADING,
    INSTALLING,
    INSTALLED,
    ERROR,
    ;

    val isWorking: Boolean get() = this == PENDING || this == DOWNLOADING || this == INSTALLING
}
