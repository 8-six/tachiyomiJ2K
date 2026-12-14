plugins {
    alias(libs.plugins.tachi.android.library)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "eu.kanade.tachiyomi.novel.plugins"
}

dependencies {
    api(libs.jsoup)
    api(libs.kotlinx.coroutines.core)
    api(libs.kotlinx.serialization.json)
    api(libs.okhttp)
    implementation(libs.quickjs.kt.android)
    testImplementation(libs.quickjs.kt.jvm)
    testImplementation(libs.okhttp.mockwebserver)
}
