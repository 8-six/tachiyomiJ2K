package eu.kanade.tachiyomi.extension

/** What each extension library version may use from the host, and whether the host loads it. */
object LibCompatibility {
    fun classify(libVersion: Double?): LibCompatClass =
        when {
            libVersion == null || !libVersion.isFinite() -> LibCompatClass.Malformed
            libVersion < ExtensionLoader.LIB_VERSION_MIN -> LibCompatClass.TooOld
            libVersion > ExtensionLoader.LIB_VERSION_MAX -> LibCompatClass.TooNew
            else -> LibCompatClass.Supported
        }

    fun classifyVersionName(versionName: String?): LibCompatClass =
        classify(versionName?.let(ExtensionLoader::libVersionOf))

    /** Empty for a version that the host does not load, because none of its APIs are promised. */
    fun featuresOf(libVersion: Double?): Set<LibCompatFeature> {
        if (libVersion == null || classify(libVersion) != LibCompatClass.Supported) {
            return emptySet()
        }

        return LibCompatFeature.entries.filterTo(mutableSetOf()) { feature -> feature.since <= libVersion }
    }
}
