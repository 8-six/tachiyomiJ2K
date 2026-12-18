plugins {
    alias(libs.plugins.tachi.android.library)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "eu.kanade.tachiyomi.source.local"

    lint {
        // The transitive androidx.preference dependency ships an obsolete lifecycle lint check.
        disable += "ObsoleteLintCustomCheck"
    }
}

dependencies {
    api(projects.sourceApi)

    implementation(libs.junrar)

    testImplementation(projects.core.novel)
    testImplementation(libs.kotlinx.coroutines.test)
}
