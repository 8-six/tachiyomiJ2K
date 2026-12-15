plugins {
    alias(libs.plugins.tachi.android.library)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "eu.kanade.tachiyomi.novel.plugins"

    defaultConfig {
        consumerProguardFiles("consumer-rules.pro")
    }
}

dependencies {
    api(libs.jsoup)
    api(libs.kotlinx.coroutines.core)
    api(libs.kotlinx.serialization.json)
    api(libs.okhttp)
    implementation(libs.quickjs.kt.android)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.quickjs.kt.jvm)
    testImplementation(libs.okhttp.mockwebserver)
}

// Unit tests use quickjs-kt-jvm; the Android artifact would try to load libquickjs.so on the JVM.
configurations.matching { it.name.endsWith("UnitTestRuntimeClasspath") }.configureEach {
    exclude(group = "io.github.dokar3", module = "quickjs-kt-android")
}
