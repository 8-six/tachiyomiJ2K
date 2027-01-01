plugins {
    alias(libs.plugins.tachi.android.library)
    alias(libs.plugins.tachi.android.compose)
}

android {
    namespace = "eu.kanade.tachiyomi.core.ui"
}

dependencies {
    api(projects.core.designsystem)
    api(projects.core.domain)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.palette.ktx)
    implementation(libs.androidx.window)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.compose.material.icons.core)
    implementation(libs.jsoup)

    testImplementation(libs.kotlinx.coroutines.test)
}

// The whole design kit is one tall picture, held twice to compare it.
tasks.withType<Test>().configureEach { maxHeapSize = "1g" }
