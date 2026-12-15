plugins {
    alias(libs.plugins.tachi.android.library)
    alias(libs.plugins.tachi.android.compose)
    alias(libs.plugins.metro)
}

android {
    namespace = "eu.kanade.tachiyomi.feature.reader.manga"
}

dependencies {
    api(projects.feature.reader.shared)
    implementation(projects.core.designsystem)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    testImplementation(projects.core.testing)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.sqldelight.sqlite.driver)
}
