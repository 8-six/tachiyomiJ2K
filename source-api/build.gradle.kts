plugins {
    alias(libs.plugins.tachi.android.library)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "eu.kanade.tachiyomi.source.api"
}

dependencies {
    api(libs.androidx.preference)
    api(libs.injekt)
    api(libs.jsoup)
    api(libs.kotlinx.coroutines.core)
    api(libs.kotlinx.serialization.json)
    api(libs.okhttp)
    api(libs.rxjava)
}
