plugins {
    alias(libs.plugins.tachi.android.library)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "eu.kanade.tachiyomi.core.extension"

    // The Shizuku user service is an AIDL binder, the same interface as J2K's.
    buildFeatures {
        aidl = true
    }

    lint {
        // The transitive androidx.preference dependency ships an obsolete lifecycle lint check.
        disable += "ObsoleteLintCustomCheck"
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    api(projects.core.domain)
    api(projects.sourceApi)
    api(projects.sourceNovelPlugins)
    implementation(libs.kotlinx.serialization.protobuf)
    implementation(libs.shizuku.api)
    implementation(libs.shizuku.provider)
    testImplementation(libs.junit4)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.quickjs.kt.jvm)
    testImplementation(libs.robolectric)
    testRuntimeOnly(libs.junit.vintage.engine)
}

// Unit tests use quickjs-kt-jvm; the Android artifact would try to load libquickjs.so on the JVM.
configurations.matching { it.name.endsWith("UnitTestRuntimeClasspath") }.configureEach {
    exclude(group = "io.github.dokar3", module = "quickjs-kt-android")
}
