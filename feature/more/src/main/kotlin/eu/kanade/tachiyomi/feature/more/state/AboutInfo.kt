package eu.kanade.tachiyomi.feature.more.state

/** What the About screen shows of this build; the app fills it from its BuildConfig. */
data class AboutInfo(
    val versionName: String,
    val buildType: String,
    val buildTime: String? = null,
)
