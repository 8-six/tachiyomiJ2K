plugins {
    alias(libs.plugins.tachi.android.library)
}

android {
    namespace = "eu.kanade.tachiyomi.core.network"

    lint {
        // The transitive androidx.preference dependency ships an obsolete lifecycle lint check.
        disable += "ObsoleteLintCustomCheck"
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    api(projects.sourceApi)
    api(libs.okhttp)
    implementation(libs.okhttp.brotli)
    implementation(libs.okhttp.dnsoverhttps)
    implementation(libs.okhttp.zstd)
    testImplementation(libs.junit4)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.robolectric)
    testRuntimeOnly(libs.junit.vintage.engine)
}
