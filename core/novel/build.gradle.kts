plugins {
    alias(libs.plugins.tachi.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    api(libs.jsoup)
    api(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.okhttp)

    testImplementation(libs.kotlinx.coroutines.test)
}
