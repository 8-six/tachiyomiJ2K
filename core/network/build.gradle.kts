plugins {
    alias(libs.plugins.tachi.android.library)
}

android {
    namespace = "eu.kanade.tachiyomi.core.network"
}

dependencies {
    api(projects.sourceApi)
    api(libs.okhttp)
    implementation(libs.okhttp.brotli)
    implementation(libs.okhttp.dnsoverhttps)
    implementation(libs.okhttp.zstd)
    testImplementation(libs.okhttp.mockwebserver)
}
